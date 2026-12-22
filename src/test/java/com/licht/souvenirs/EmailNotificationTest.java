package com.licht.souvenirs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.licht.souvenirs.service.EmailService;
import com.licht.souvenirs.service.PayPalClient.Capture;
import com.licht.souvenirs.service.PayPalClient.PayPalException;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

class EmailNotificationTest extends ApiTestSupport {
    private static final String NOTIFY_EMAIL = "info@lichtsignaturesouvenirs.store";

    @MockitoSpyBean EmailService email;

    @Test
    void notificationAddressDefaultsToConfiguredInbox() {
        assertThat(email.adminNotifyAddress()).isEqualTo(NOTIFY_EMAIL);
    }

    @Test
    void authAndPasswordResetSendNotificationsWithoutLeakingToken() throws Exception {
        String addr = unique("user") + "@test.local";
        register(addr);
        verify(email, atLeastOnce()).notifyAdmin(contains("New customer registration"), contains(addr));

        Res forgot = post("/api/auth/forgot-password", Map.of("email", addr), null);
        assertThat(forgot.status()).isEqualTo(200);

        ArgumentCaptor<String> bodyCap = ArgumentCaptor.forClass(String.class);
        verify(email, atLeastOnce()).notifyAdmin(contains("Password reset requested"), bodyCap.capture());
        assertThat(bodyCap.getValue()).contains(addr).doesNotContain("/reset-password?token=");

        // Customer still receives the actual reset link.
        ArgumentCaptor<String> custBody = ArgumentCaptor.forClass(String.class);
        verify(email, atLeastOnce()).send(eq(addr), contains("Reset your password"), custBody.capture());
        assertThat(custBody.getValue()).contains("/reset-password?token=");
    }

    @Test
    void orderAndAdminStatusAndPaymentUpdatesNotifyBothParties() throws Exception {
        var p = product("45.00", 5);
        String bag = addToCart(p, 1, null, null);
        Res co = checkout(bag, null, "BANK_TRANSFER");
        assertThat(co.status()).isEqualTo(200);
        String orderNumber = co.body().path("order").path("orderNumber").asText();
        long orderId = co.body().path("order").path("id").asLong();
        String buyer = co.body().path("order").path("email").asText();

        verify(email, atLeastOnce()).send(eq(buyer), contains(orderNumber), contains("Order number: " + orderNumber));
        verify(email, atLeastOnce()).notifyAdmin(contains("New order " + orderNumber), contains(buyer));

        Res upd = call(HttpMethod.PATCH, "/api/admin/orders/" + orderId,
                Map.of("status", "SHIPPED", "paymentStatus", "PAID", "carrier", "Royal Mail", "trackingNumber", "RM12345"),
                adminToken(), null);
        assertThat(upd.status()).isEqualTo(200);

        verify(email, atLeastOnce()).send(eq(buyer), contains("Order " + orderNumber + " update"), contains("RM12345"));
        verify(email, atLeastOnce()).notifyAdmin(contains("Order status updated"), contains(orderNumber));
        verify(email, atLeastOnce()).send(eq(buyer), contains("Payment update for order " + orderNumber), contains("paid"));
        verify(email, atLeastOnce()).notifyAdmin(contains("Payment status updated"), contains(orderNumber));
    }

    @Test
    void payPalSuccessAndFailureNotifyImmediately() throws Exception {
        when(paypal.enabled()).thenReturn(true);
        when(paypal.clientId()).thenReturn("test-client-id");
        when(paypal.createOrder(anyString(), any(), eq("GBP"), anyString()))
                .thenAnswer(inv -> "PP-" + inv.getArgument(0));

        var p = product("30.00", 5);
        Res co = checkout(addToCart(p, 1, null, null), null, "PAYPAL");
        String orderNumber = co.body().path("order").path("orderNumber").asText();
        String ppId = co.body().get("paypalOrderId").asText();
        String total = co.body().path("order").path("total").asText();

        // Failure (declined card throws ApiException -> rollback; notifyAdminNow must still fire)
        when(paypal.capture(ppId)).thenThrow(new PayPalException("declined", "INSTRUMENT_DECLINED", 422));
        Res fail = post("/api/payments/paypal/capture", Map.of("orderNumber", orderNumber, "paypalOrderId", ppId), null);
        assertThat(fail.status()).isEqualTo(402);
        verify(email, atLeastOnce()).notifyAdminNow(contains("PayPal payment failed"), contains(orderNumber));

        // Capture declined status (returns 402 -> rollback; customer + admin immediate alerts)
        org.mockito.Mockito.doReturn(new Capture("DECLINED", "CAP-FAIL", "DECLINED", new BigDecimal(total), "GBP", null))
                .when(paypal).capture(ppId);
        Res capFail = post("/api/payments/paypal/capture", Map.of("orderNumber", orderNumber, "paypalOrderId", ppId), null);
        assertThat(capFail.status()).isEqualTo(402);
        verify(email, atLeastOnce()).sendNow(anyString(), contains("Payment failed for order " + orderNumber), anyString());
        verify(email, atLeastOnce()).notifyAdminNow(contains("PayPal payment failed"), contains("CAP-FAIL"));

        // Payment success (receipt sent to customer + full summary sent to admin)
        org.mockito.Mockito.doReturn(new Capture("COMPLETED", "CAP-OK", "COMPLETED", new BigDecimal(total), "GBP", null))
                .when(paypal).capture(ppId);
        Res ok = post("/api/payments/paypal/capture", Map.of("orderNumber", orderNumber, "paypalOrderId", ppId), null);
        assertThat(ok.status()).isEqualTo(200);
        verify(email, atLeastOnce()).notifyAdmin(contains("New order " + orderNumber + " (PAID)"), contains("PAID"));
    }

    @Test
    void enquiryAndNewsletterNotifyAdmin() throws Exception {
        String subEmail = unique("sub") + "@test.local";
        Res sub = post("/api/newsletter", Map.of("email", subEmail), null);
        assertThat(sub.status()).isEqualTo(200);
        verify(email, atLeastOnce()).notifyAdmin(contains("New newsletter subscriber"), contains(subEmail));

        String enqEmail = unique("enq") + "@test.local";
        Res enq = post("/api/enquiries", Map.of(
                "type", "CONTACT",
                "fullName", "Alex Example",
                "email", enqEmail,
                "message", "Hello from test"
        ), null);
        assertThat(enq.status()).isEqualTo(200);
        verify(email, atLeastOnce()).send(eq(enqEmail), contains("received your enquiry"), anyString());
        verify(email, atLeastOnce()).notifyAdmin(contains("New contact enquiry from Alex Example"), contains(enqEmail));
    }

    @Test
    void emailLogsAreAdminOnlyRedactTokensAndSupportSafeResend() throws Exception {
        // Trigger a password-reset email and an enquiry notification
        String addr = unique("loguser") + "@test.local";
        register(addr);
        post("/api/auth/forgot-password", Map.of("email", addr), null);
        post("/api/enquiries", Map.of(
                "type", "CONTACT",
                "fullName", "Retry Tester",
                "email", unique("retry") + "@test.local",
                "message", "Check email log resend"
        ), null);

        // Wait briefly for async email task executor to persist logs
        Thread.sleep(600);

        // Admin-only authorization check
        assertThat(get("/api/admin/emails", null).status()).isEqualTo(401);
        String customer = register(unique("custlog") + "@test.local");
        assertThat(get("/api/admin/emails", customer).status()).isEqualTo(403);

        String admin = adminToken();
        Res list = get("/api/admin/emails?size=50", admin);
        assertThat(list.status()).isEqualTo(200);
        var rows = list.body().path("content");
        assertThat(rows.size()).isGreaterThan(0);

        Long redactedId = null;
        Long retryableId = null;
        for (var row : rows) {
            // Without SMTP configured, status must be LOGGED_DEV (never falsely SENT)
            assertThat(row.path("status").asText()).isEqualTo("LOGGED_DEV");
            if (row.path("redacted").asBoolean()) {
                assertThat(row.path("body").asText()).doesNotContain("?token=").contains("Redacted");
                redactedId = row.path("id").asLong();
            } else if (row.path("subject").asText().contains("New contact enquiry from Retry Tester")) {
                retryableId = row.path("id").asLong();
            }
        }
        assertThat(redactedId).isNotNull();
        assertThat(retryableId).isNotNull();

        // Resending redacted security token emails is refused
        assertThat(post("/api/admin/emails/" + redactedId + "/resend", null, admin).status()).isEqualTo(400);

        // Resending normal notification increments attempts safely
        Res retried = post("/api/admin/emails/" + retryableId + "/resend", null, admin);
        assertThat(retried.status()).isEqualTo(200);
        assertThat(retried.body().path("attempts").asInt()).isEqualTo(2);
    }
}
