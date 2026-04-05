package com.fees.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.net.URI;
import java.net.URISyntaxException;

@Configuration
public class DataSourceConfig {

    @Bean
    @Primary
    public DataSource dataSource() throws URISyntaxException {
        String rawUrl = System.getenv("DATABASE_URL");
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalStateException(
                    "DATABASE_URL environment variable is not set. Please provision a database.");
        }

        // Usually provided: postgresql://user:password@host:port/database
        // JDBC needs: jdbc:postgresql://host:port/database
        String jdbcUrl;
        String username;
        String password;

        if (rawUrl.startsWith("postgresql://") || rawUrl.startsWith("postgres://")) {
            URI uri = new URI(rawUrl);
            String host = uri.getHost();
            int port = uri.getPort() == -1 ? 5432 : uri.getPort();
            String path = uri.getPath(); // /database
            jdbcUrl = "jdbc:postgresql://" + host + ":" + port + path;
            String userInfo = uri.getUserInfo();
            if (userInfo != null && userInfo.contains(":")) {
                String[] parts = userInfo.split(":", 2);
                username = parts[0];
                password = parts[1];
            } else {
                username = userInfo;
                password = "";
            }
        } else if (rawUrl.startsWith("jdbc:")) {
            jdbcUrl = rawUrl;
            username = System.getenv("PGUSER");
            password = System.getenv("PGPASSWORD");
        } else {
            throw new IllegalStateException("Unrecognised DATABASE_URL format: " + rawUrl);
        }

        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(jdbcUrl);
        ds.setUsername(username);
        ds.setPassword(password);
        ds.setDriverClassName("org.postgresql.Driver");
        ds.setMaximumPoolSize(10);
        ds.setMinimumIdle(2);
        ds.setConnectionTimeout(30_000);
        ds.setIdleTimeout(600_000);
        ds.setMaxLifetime(1_800_000);
        return ds;
    }
}
