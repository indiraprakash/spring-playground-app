package com.example.webapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.jdbc.core.JdbcTemplate;

class ExpiredCustomerCleanupTest {

    private JdbcTemplate jdbcTemplate;
    private ExpiredCustomerCleanup cleanup;
    private CustomerEventPublisher customerEventPublisher;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL(
                "jdbc:h2:mem:customer-cleanup-" + System.nanoTime()
                        + ";DB_CLOSE_DELAY=-1"
        );
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("""
                CREATE TABLE customers (
                    id BIGINT PRIMARY KEY,
                    created_at TIMESTAMP WITH TIME ZONE NOT NULL
                )
                """);
        customerEventPublisher = Mockito.mock(CustomerEventPublisher.class);
                cleanup = new ExpiredCustomerCleanup(
                        jdbcTemplate,
                        Duration.ofDays(3),
                        customerEventPublisher
                );
    }

    @Test
    void deletesOnlyCustomersOlderThanRetentionPeriod() {
        Instant now = Instant.now();
        jdbcTemplate.update(
                "INSERT INTO customers (id, created_at) VALUES (?, ?)",
                1,
                Timestamp.from(now.minus(Duration.ofDays(4)))
        );
        jdbcTemplate.update(
                "INSERT INTO customers (id, created_at) VALUES (?, ?)",
                2,
                Timestamp.from(now.minus(Duration.ofHours(12)))
        );

        assertThat(cleanup.deleteExpiredCustomers()).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customers",
                Long.class
        )).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customers WHERE id = 2",
                Long.class
        )).isEqualTo(1);
        verify(customerEventPublisher).publishCustomerChanged();
    }

    @Test
    void doesNotPublishWhenNoCustomersExpire() {
        assertThat(cleanup.deleteExpiredCustomers()).isZero();
        verify(customerEventPublisher, never()).publishCustomerChanged();
    }

    @Test
    void rejectsNonPositiveRetentionPeriod() {
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> new ExpiredCustomerCleanup(
                        jdbcTemplate,
                        Duration.ZERO,
                        customerEventPublisher
                )
        ).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Customer retention period must be positive");
    }
}
