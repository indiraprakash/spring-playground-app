package com.example.customer.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerService {

    private final JdbcTemplate jdbcTemplate;

    public CustomerService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public String getCustomerInfo(Long customerId) {
        return "Customer ID: " + customerId;
    }

    public List<Customer> getCustomers() {
        return jdbcTemplate.query(
                "SELECT id, name, email FROM customers ORDER BY id",
                (resultSet, rowNumber) -> new Customer(
                        resultSet.getLong("id"),
                        resultSet.getString("name"),
                        resultSet.getString("email")
                )
        );
    }

    public boolean validateCustomer(String email) {
        return email != null && email.contains("@");
    }

    public Long createCustomer(String name, String email) {
        Long id = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(id), 0) + 1 FROM customers",
                Long.class
        );
        jdbcTemplate.update(
                "INSERT INTO customers (id, name, email) VALUES (?, ?, ?)",
                id, name, email
        );
        return id;
    }

    public record Customer(Long id, String name, String email) {}
}
