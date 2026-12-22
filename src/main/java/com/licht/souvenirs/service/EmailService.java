package com.licht.souvenirs.service;

import com.licht.souvenirs.domain.EmailLog;
import com.licht.souvenirs.repo.Repositories.EmailLogRepository;
import com.licht.souvenirs.web.ApiException;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Sends transactional email over SMTP when SMTP_HOST is configured;
 * otherwise logs the message (status LOGGED_DEV, never falsely marked SENT) so local development works.
 * Inside a transaction, sending waits until it commits, so a rolled-back checkout never emails anyone.
 * Every attempt is recorded in email_logs with secret reset/verification token links redacted.
 */
@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String REDACTED_PLACEHOLDER = "[Redacted: contains a single-use security link]";

    private final ObjectProvider<JavaMailSender> sender;
    private final TaskExecutor executor;
    private final EmailLogRepository emailLogs;
    private final String smtpHost;
    private final String smtpUsername;
    private final String smtpPassword;
    private final String from;
    private final String adminNotify;
    private final boolean logBodies;

    public EmailService(ObjectProvider<JavaMailSender> sender,
                        @Qualifier("applicationTaskExecutor") TaskExecutor executor,
                        EmailLogRepository emailLogs,
                        @Value("${spring.mail.host:}") String smtpHost,
                        @Value("${spring.mail.username:}") String smtpUsername,
                        @Value("${spring.mail.password:}") String smtpPassword,
                        @Value("${app.mail.from}") String from,
                        @Value("${app.mail.admin-notify:}") String adminNotify,
                        @Value("${app.mail.log-bodies:false}") boolean logBodies) {
        this.sender = sender;
        this.executor = executor;
        this.emailLogs = emailLogs;
        this.smtpHost = smtpHost;
        this.smtpUsername = smtpUsername;
        this.smtpPassword = smtpPassword;
        this.from = from;
        this.adminNotify = adminNotify;
        this.logBodies = logBodies;
        if (smtpHost == null || smtpHost.isBlank()) {
            log.warn("SMTP_HOST is not set: emails (including password resets) are logged as LOGGED_DEV, not sent.");
        } else if (smtpUsername != null && !smtpUsername.isBlank() && (smtpPassword == null || smtpPassword.isBlank())) {
            log.warn("SMTP_PASSWORD is not set for {}: emails are logged as LOGGED_DEV until SMTP_PASSWORD is configured.", smtpUsername);
        }
    }

    public void send(String to, String subject, String body) {
        if (to == null || to.isBlank() || to.indexOf('\r') >= 0 || to.indexOf('\n') >= 0) {
            log.warn("Refusing to send email to an invalid address");
            return;
        }
        String safeTo = to.trim();
        String safeSubject = headerSafe(subject);
        Runnable task = () -> deliver(safeTo, safeSubject, body, null);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executor.execute(task);
                }
            });
        } else {
            executor.execute(task);
        }
    }

    public void notifyAdmin(String subject, String body) {
        if (adminNotify != null && !adminNotify.isBlank()) send(adminNotify, subject, body);
        else log.info("[mail:admin] {}\n{}", headerSafe(subject), logBodies ? body : "(body hidden)");
    }

    /** Sends immediately without waiting for transaction commit (use for failure alerts before throwing). */
    public void sendNow(String to, String subject, String body) {
        if (to == null || to.isBlank() || to.indexOf('\r') >= 0 || to.indexOf('\n') >= 0) {
            log.warn("Refusing to send email to an invalid address");
            return;
        }
        String safeTo = to.trim();
        String safeSubject = headerSafe(subject);
        executor.execute(() -> deliver(safeTo, safeSubject, body, null));
    }

    /** Sends an admin alert immediately without waiting for transaction commit. */
    public void notifyAdminNow(String subject, String body) {
        if (adminNotify != null && !adminNotify.isBlank()) sendNow(adminNotify, subject, body);
        else log.info("[mail:admin] {}\n{}", headerSafe(subject), logBodies ? body : "(body hidden)");
    }

    public String adminNotifyAddress() {
        return adminNotify;
    }

    /** Retries sending an existing logged email without creating any duplicate order or payment. */
    @Transactional
    public EmailLog resend(Long id) {
        EmailLog entry = emailLogs.findById(id).orElseThrow(() -> ApiException.notFound("Email log"));
        if (entry.isRedacted()) {
            throw ApiException.badRequest("Security emails with single-use links cannot be resent from the log. Ask the user to request a new link.");
        }
        return deliver(entry.getRecipient(), entry.getSubject(), entry.getBody() == null ? "" : entry.getBody(), entry);
    }

    /** Collapses line breaks and control characters so user-supplied text cannot add mail headers. */
    static String headerSafe(String s) {
        if (s == null) return "";
        String flat = s.replaceAll("[\\r\\n\\t\\x00-\\x1F\\x7F]+", " ").trim();
        return flat.length() > 200 ? flat.substring(0, 200) : flat;
    }

    private static boolean containsSecretLink(String body) {
        return body != null && (body.contains("/reset-password?token=") || body.contains("/verify-email?token="));
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private EmailLog deliver(String to, String subject, String body, EmailLog existing) {
        EmailLog entry = existing != null ? existing : new EmailLog();
        if (existing == null) {
            boolean redacted = containsSecretLink(body);
            entry.setRecipient(truncate(to, 200));
            entry.setSubject(truncate(subject, 240));
            entry.setRedacted(redacted);
            entry.setBody(redacted ? REDACTED_PLACEHOLDER : truncate(body, 8000));
            entry.setAttempts(1);
        } else {
            entry.setAttempts(entry.getAttempts() + 1);
        }

        boolean missingPassword = smtpUsername != null && !smtpUsername.isBlank()
                && (smtpPassword == null || smtpPassword.isBlank());
        if (smtpHost == null || smtpHost.isBlank() || missingPassword || sender.getIfAvailable() == null) {
            if (logBodies) log.info("[mail:dev] to={} subject=\"{}\"\n{}", to, subject, body);
            else log.info("[mail:dev] to={} subject=\"{}\" (body hidden; set MAIL_LOG_BODIES=true to show)", to, subject);
            entry.setStatus(EmailLog.Status.LOGGED_DEV);
            entry.setErrorMessage(missingPassword
                    ? "SMTP_PASSWORD is not configured; email was logged locally and not delivered over SMTP."
                    : "SMTP_HOST is not configured; email was logged locally and not delivered over SMTP.");
            return saveQuietly(entry);
        }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(from);
            m.setTo(to);
            m.setSubject(subject);
            m.setText(body);
            sender.getObject().send(m);
            entry.setStatus(EmailLog.Status.SENT);
            entry.setErrorMessage(null);
            entry.setSentAt(Instant.now());
        } catch (Exception e) {
            String detail = e.getClass().getSimpleName() + ": " + (e.getMessage() == null ? "no message" : e.getMessage());
            log.warn("Failed to send email to {} (subject=\"{}\"): {}", to, subject, detail);
            entry.setStatus(EmailLog.Status.FAILED);
            entry.setErrorMessage(truncate(detail, 1000));
        }
        return saveQuietly(entry);
    }

    private EmailLog saveQuietly(EmailLog entry) {
        try {
            return emailLogs.save(entry);
        } catch (Exception e) {
            log.warn("Could not persist email log entry for {}: {}", entry.getRecipient(), e.getMessage());
            return entry;
        }
    }
}
