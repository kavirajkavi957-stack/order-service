package com.example.order.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderRepositoryTest {

    private OrderRepository repository;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:orderdb;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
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

    private Order saveOrder(long productId, int quantity, String total) {
        return repository.save(new Order(null, productId, quantity, new BigDecimal(total), "CREATED"));
    }

    @Test
    void saveAssignsGeneratedId() {
        Order saved = saveOrder(6, 2, "110000.00");

        assertNotNull(saved.id());
        assertEquals(6L, saved.productId());
    }

    @Test
    void findByIdReturnsSavedOrder() {
        Order saved = saveOrder(6, 2, "110000.00");

        Order found = repository.findById(saved.id()).orElseThrow();

        assertEquals(2, found.quantity());
        assertEquals(new BigDecimal("110000.00"), found.totalPrice());
        assertEquals("CREATED", found.status());
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        assertTrue(repository.findById(999L).isEmpty());
    }

    @Test
    void findAllReturnsOrdersInIdOrder() {
        Order first = saveOrder(1, 1, "10.00");
        Order second = saveOrder(2, 3, "30.00");

        List<Order> all = repository.findAll();

        assertEquals(2, all.size());
        assertEquals(first.id(), all.get(0).id());
        assertEquals(second.id(), all.get(1).id());
    }
}