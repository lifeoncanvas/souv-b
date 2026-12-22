package com.licht.souvenirs.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Maps a Supabase PostgreSQL connection string to Spring datasource properties.
 *
 * <p>Supabase Dashboard -> Connect gives a URI such as:
 * {@code postgresql://postgres.PROJECT_REF:PASSWORD@aws-0-REGION.pooler.supabase.com:6543/postgres}
 * or direct {@code postgresql://postgres:PASSWORD@db.PROJECT_REF.supabase.co:5432/postgres}.
 * This converts {@code DATABASE_URL} (or {@code SUPABASE_DB_URL}) into JDBC settings with TLS enforced,
 * and disables server-side prepared statements ({@code prepareThreshold=0}) when using Supabase's
 * PgBouncer transaction pooler (port 6543).
 */
public class SupabaseDataSourceEnvironment implements EnvironmentPostProcessor, Ordered {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        if (Arrays.asList(env.getActiveProfiles()).contains("local")) return;
        if (env.containsProperty("spring.datasource.url")) return;

        String raw = stripQuotes(env.getProperty("DATABASE_URL", ""));
        if (raw.isEmpty()) {
            raw = stripQuotes(env.getProperty("SUPABASE_DB_URL", ""));
        }
        if (raw.isEmpty() || raw.contains("[YOUR-PASSWORD]")) {
            if (Arrays.asList(env.getActiveProfiles()).contains("prod")) {
                // A live server must never quietly start on an empty local database.
                throw new IllegalStateException("""

                        No database configured. The "prod" profile is active, so DATABASE_URL (Supabase PostgreSQL)
                        must be set in /etc/licht/api.env (see deploy/api.env.example):
                          DATABASE_URL=postgresql://postgres.vpwsmhsvtzzstritpfoe:PASSWORD@aws-0-eu-west-2.pooler.supabase.com:6543/postgres?sslmode=require&currentSchema=licht
                        """);
            }
            useLocalFallback(env);
            return;
        }

        Map<String, Object> props = new HashMap<>();
        String schema = parseConnection(raw, props, "spring.datasource.url", "spring.datasource.username", "spring.datasource.password");
        if (schema != null) {
            props.put("spring.flyway.default-schema", schema);
            props.put("spring.flyway.schemas", schema);
            props.put("spring.jpa.properties.hibernate.default_schema", schema);
        }

        // Optional DIRECT_URL (Supabase session pooler :5432) for Flyway migrations
        String direct = stripQuotes(env.getProperty("DIRECT_URL", ""));
        if (!direct.isEmpty() && !direct.contains("[YOUR-PASSWORD]")) {
            String directSchema = parseConnection(direct, props, "spring.flyway.url", "spring.flyway.user", "spring.flyway.password");
            if (directSchema != null) {
                props.put("spring.flyway.default-schema", directSchema);
                props.put("spring.flyway.schemas", directSchema);
            }
        }

        // Explicit DATABASE_USERNAME / DATABASE_PASSWORD win over credentials embedded in the URL.
        String user = env.getProperty("DATABASE_USERNAME");
        String pass = env.getProperty("DATABASE_PASSWORD");
        if (user != null && !user.isBlank()) props.put("spring.datasource.username", user);
        if (pass != null && !pass.isBlank()) props.put("spring.datasource.password", pass);

        env.getPropertySources().addFirst(new MapPropertySource("supabaseDataSource", props));
    }

    private static String parseConnection(String raw, Map<String, Object> props, String urlKey, String userKey, String passKey) {
        String schema = null;
        if (raw.startsWith("jdbc:")) {
            String jdbcUrl = raw;
            if (isSupabaseTransactionPooler(jdbcUrl) && !jdbcUrl.contains("prepareThreshold=")) {
                jdbcUrl += (jdbcUrl.contains("?") ? "&" : "?") + "prepareThreshold=0";
            }
            props.put(urlKey, jdbcUrl);
            int qi = jdbcUrl.indexOf('?');
            if (qi >= 0) schema = parseQuery(jdbcUrl.substring(qi + 1)).get("currentSchema");
        } else if (raw.startsWith("postgres://") || raw.startsWith("postgresql://")) {
            URI uri = URI.create(raw.replaceFirst("^postgres(ql)?://", "http://"));
            Map<String, String> query = parseQuery(uri.getRawQuery());
            query.remove("channel_binding");
            query.remove("pgbouncer"); // Prisma-specific flag; pgjdbc uses prepareThreshold=0 instead.
            query.putIfAbsent("sslmode", "require");
            if (uri.getPort() == 6543 || isSupabaseTransactionPooler(uri.getHost() + ":" + uri.getPort())) {
                // Supabase Transaction Pooler (PgBouncer) requires prepareThreshold=0 for JPA/Hibernate.
                query.putIfAbsent("prepareThreshold", "0");
            }
            schema = query.get("currentSchema");
            String port = uri.getPort() > 0 ? ":" + uri.getPort() : "";
            String path = (uri.getRawPath() == null || uri.getRawPath().isBlank()) ? "/postgres" : uri.getRawPath();
            String q = query.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining("&"));
            props.put(urlKey, "jdbc:postgresql://" + uri.getHost() + port + path + "?" + q);
            String userInfo = uri.getRawUserInfo();
            if (userInfo != null) {
                int i = userInfo.indexOf(':');
                props.put(userKey, decode(i < 0 ? userInfo : userInfo.substring(0, i)));
                if (i >= 0) props.put(passKey, decode(userInfo.substring(i + 1)));
            }
        } else {
            throw new IllegalStateException("DATABASE_URL / DIRECT_URL must start with postgresql:// (Supabase) or jdbc:postgresql://");
        }
        return schema;
    }

    private static String stripQuotes(String s) {
        if (s == null) return "";
        String t = s.trim();
        if (t.length() >= 2 && ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'")))) {
            return t.substring(1, t.length() - 1).trim();
        }
        return t;
    }

    private static boolean isSupabaseTransactionPooler(String urlOrHost) {
        if (urlOrHost == null) return false;
        return urlOrHost.contains("pooler.supabase.com") && urlOrHost.contains(":6543");
    }

    /**
     * No DATABASE_URL (a fresh clone without backend/.env): start on the embedded H2 file database with the
     * same settings as the "local" profile, so the app runs out of the box with the seeded catalogue.
     * Production must always set DATABASE_URL (Supabase PostgreSQL) — announced loudly in the log.
     */
    private static void useLocalFallback(ConfigurableEnvironment env) {
        System.err.println("""

                ************************************************************************************
                 DATABASE_URL is not set, so the backend is starting on a LOCAL embedded database
                 (backend/data/) with sample products. Fine for development; NEVER for production.
                 To use Supabase PostgreSQL, set DATABASE_URL in backend/.env (see .env.example).
                ************************************************************************************
                """);
        env.addActiveProfile("local");
        Map<String, Object> props = new HashMap<>();
        props.put("spring.datasource.driver-class-name", "org.h2.Driver");
        props.put("spring.datasource.url",
                "jdbc:h2:file:./data/licht;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH");
        props.put("spring.datasource.username", "sa");
        props.put("spring.datasource.password", "");
        props.put("app.mail.log-bodies", "true");
        props.put("springdoc.swagger-ui.enabled", "true");
        props.put("springdoc.api-docs.enabled", "true");
        if (env.getProperty("JWT_SECRET", "").isBlank()) {
            // Accepted by JwtService only while the "local" profile is active.
            props.put("app.jwt.secret", "local-profile-only-secret-licht-signature-souvenirs");
        }
        env.getPropertySources().addFirst(new MapPropertySource("localFallbackDataSource", props));
    }

    private static Map<String, String> parseQuery(String q) {
        Map<String, String> m = new java.util.LinkedHashMap<>();
        if (q == null || q.isBlank()) return m;
        for (String part : q.split("&")) {
            int i = part.indexOf('=');
            if (i > 0) m.put(part.substring(0, i), part.substring(i + 1));
        }
        return m;
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    @Override
    public int getOrder() {
        // After Boot's config-data processing, so values imported from backend/.env are visible.
        return Ordered.LOWEST_PRECEDENCE;
    }
}
