package com.example.order.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderRepositoryStatusTest {

    private OrderRepository repository;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:statusdb;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP TABLE IF EXISTS orders");
        jdbcTemplate.execute("""
                CREATE TABLE orders (
                  id BIGINT AUTO_INCREMENT PRIMARY KEY,
                  product_id BIGINT NOT NULL,
                  quantity INT NOT NULL,
                  total_price DECIMAL(12,2) NOT NULL,
                  status VARCHAR(20) NOT NULL, created_by VARCHAR(100),
                  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )""");
        repository = new OrderRepository(jdbcTemplate);
    }

    @Test
    void pendingOrderCanBeMarkedPaid() {
        Order saved = repository.save(new Order(null, 1L, 1, new BigDecimal("10.00"), "PENDING"));

        assertEquals(1, repository.updateStatus(saved.id(), "PAID"));
        assertEquals("PAID", repository.findById(saved.id()).orElseThrow().status());
    }

    @Test
    void secondUpdateIsIgnoredSoRepeatedEventsAreHarmless() {
        Order saved = repository.save(new Order(null, 1L, 1, new BigDecimal("10.00"), "PENDING"));
        repository.updateStatus(saved.id(), "PAID");

        assertEquals(0, repository.updateStatus(saved.id(), "PAYMENT_FAILED"));
        assertEquals("PAID", repository.findById(saved.id()).orElseThrow().status());
    }

    @Test
    void unknownOrderUpdatesNothing() {
        assertEquals(0, repository.updateStatus(999L, "PAID"));
    }
}