package com.daena.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Normalizes the PostgreSQL JDBC URL before Hikari uses it.
 *
 * <p>Railway's Postgres service supplies {@code DATABASE_URL} in
 * {@code postgresql://user:password@host:port/db} form (also
 * {@code postgres://...}). The pgjdbc driver only accepts
 * {@code jdbc:postgresql://...}, so a raw reference variable fails
 * startup with a dialect/connection error. This bean converts the
 * URL and extracts embedded credentials when explicit
 * {@code DATABASE_USERNAME}/{@code DATABASE_PASSWORD} are not set.
 *
 * <p>Already-JDBC URLs (e.g. a Supabase pooler
 * {@code jdbc:postgresql://aws-0-...pooler.supabase.com:6543/postgres})
 * and the test H2 URL pass through unchanged.
 */
@Configuration
public class DataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);

    @Bean
    public DataSource dataSource(DataSourceProperties props, Environment env) {
        String url = props.getUrl();
        String username = props.getUsername();
        String password = props.getPassword();
        String driver = props.getDriverClassName();

        boolean testProfile = java.util.Arrays.asList(env.getActiveProfiles()).contains("test");
        String rawDatabaseUrl = testProfile ? null : env.getProperty("DATABASE_URL");
        String raw = (rawDatabaseUrl != null && !rawDatabaseUrl.isBlank()) ? rawDatabaseUrl : url;

        if (raw != null && !raw.isBlank() && !raw.startsWith("jdbc:h2:")) {
            String trimmed = raw.trim();
            if (trimmed.startsWith("jdbc:postgresql://") || trimmed.startsWith("jdbc:postgres://")) {
                url = trimmed.replaceFirst("^jdbc:postgres://", "jdbc:postgresql://");
                driver = "org.postgresql.Driver";
            } else if (trimmed.startsWith("postgresql://") || trimmed.startsWith("postgres://")) {
                URI uri = URI.create(trimmed);
                String host = uri.getHost();
                int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                String db = uri.getPath() != null && uri.getPath().length() > 1
                        ? uri.getPath().substring(1) : "postgres";
                StringBuilder normalized = new StringBuilder("jdbc:postgresql://")
                        .append(host).append(':').append(port).append('/').append(db);
                if (uri.getQuery() != null && !uri.getQuery().isBlank()) {
                    normalized.append('?').append(uri.getQuery());
                }
                url = normalized.toString();
                driver = "org.postgresql.Driver";

                String uriUser = null;
                String uriPass = null;
                if (uri.getUserInfo() != null) {
                    String[] parts = uri.getUserInfo().split(":", 2);
                    uriUser = parts[0];
                    if (parts.length > 1) {
                        uriPass = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
                    }
                }
                String explicitUser = env.getProperty("DATABASE_USERNAME");
                String explicitPass = env.getProperty("DATABASE_PASSWORD");
                if (explicitUser != null && !explicitUser.isBlank()) {
                    username = explicitUser;
                } else if (uriUser != null && !uriUser.isBlank()) {
                    username = uriUser;
                }
                if (explicitPass != null && !explicitPass.isBlank()) {
                    password = explicitPass;
                } else if (uriPass != null && !uriPass.isBlank()) {
                    password = uriPass;
                }
            }
        }

        props.setUrl(url);
        props.setUsername(username);
        props.setPassword(password);
        if (driver != null && !driver.isBlank()) {
            props.setDriverClassName(driver);
        }

        String sanitized = url == null ? null : url.replaceAll("(?i)(password=)[^&]*", "$1***");
        log.info("DataSource configured: url={} user={} driver={}", sanitized, username, props.determineDriverClassName());

        return props.initializeDataSourceBuilder()
                .type(com.zaxxer.hikari.HikariDataSource.class)
                .build();
    }
}
