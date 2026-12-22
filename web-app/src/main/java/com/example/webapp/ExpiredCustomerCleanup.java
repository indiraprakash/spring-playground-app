package com.example.webapp;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExpiredCustomerCleanup {

    private final JdbcTemplate jdbcTemplate;
    private final Duration retentionPeriod;
    private final CustomerEventPublisher customerEventPublisher;

    public ExpiredCustomerCleanup(
            JdbcTemplate jdbcTemplate,
            @Value("${app.customers.retention-period:3d}") Duration retentionPeriod,
            CustomerEventPublisher customerEventPublisher
    ) {
        if (retentionPeriod.isNegative() || retentionPeriod.isZero()) {
            throw new IllegalArgumentException("Customer retention period must be positive");
        }
        this.jdbcTemplate = jdbcTemplate;
        this.retentionPeriod = retentionPeriod;
        this.customerEventPublisher = customerEventPublisher;
    }

    @Scheduled(fixedDelayString = "${app.customers.cleanup-interval:PT1H}")
    public int deleteExpiredCustomers() {
        Instant cutoff = Instant.now().minus(retentionPeriod);
        int deleted = jdbcTemplate.update(
                "DELETE FROM customers WHERE created_at < ?",
                Timestamp.from(cutoff)
        );
        if (deleted > 0) {
            customerEventPublisher.publishCustomerChanged();
        }
        return deleted;
    }
}
