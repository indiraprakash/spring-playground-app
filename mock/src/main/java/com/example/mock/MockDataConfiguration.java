package com.example.mock;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration(proxyBeanMethods = false)
@Profile("dev")
public class MockDataConfiguration {

    @Bean
    ApplicationRunner seedDevCustomers(JdbcTemplate jdbcTemplate) {
        return args -> {
            insertIfMissing(jdbcTemplate, 1L, "Alice Example", "alice@example.com");
            insertIfMissing(jdbcTemplate, 2L, "Bob Example", "bob@example.com");
            insertIfMissing(jdbcTemplate, 3L, "Carol Example", "carol@example.com");
        };
    }

    private static void insertIfMissing(
            JdbcTemplate jdbcTemplate,
            long id,
            String name,
            String email
    ) {
        int existing = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customers WHERE id = ? OR email = ?",
                Integer.class,
                id,
                email
        );
        if (existing == 0) {
            jdbcTemplate.update(
                    "INSERT INTO customers (id, name, email) VALUES (?, ?, ?)",
                    id,
                    name,
                    email
            );
        }
    }
}
