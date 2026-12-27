package com.example.order.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.util.List;
import java.util.Optional;

@Repository
public class OrderRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Order> rowMapper = (rs, rowNum) -> new Order(
            rs.getLong("id"),
            rs.getLong("product_id"),
            rs.getInt("quantity"),
            rs.getBigDecimal("total_price"),
            rs.getString("status"), rs.getString("created_by"));

    public OrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Order save(Order order) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO orders (product_id, quantity, total_price, status, created_by) VALUES (?, ?, ?, ?, ?)",
                    new String[] {"id"});
            ps.setLong(1, order.productId());
            ps.setInt(2, order.quantity());
            ps.setBigDecimal(3, order.totalPrice());
            ps.setString(4, order.status()); ps.setString(5, order.createdBy());
            return ps;
        }, keyHolder);
        long newId = keyHolder.getKey().longValue();
        return new Order(newId, order.productId(), order.quantity(), order.totalPrice(), order.status(), order.createdBy());
    }

    public Optional<Order> findById(long id) {
        return jdbcTemplate.query(
                        "SELECT id, product_id, quantity, total_price, status, created_by FROM orders WHERE id = ?",
                        rowMapper, id)
                .stream()
                .findFirst();
    }

    public List<Order> findAll() {
        return jdbcTemplate.query(
                "SELECT id, product_id, quantity, total_price, status, created_by FROM orders ORDER BY id", rowMapper);
    }

    /** Only a PENDING order can change, so a repeated event does nothing. */
    public int updateStatus(long id, String status) {
        return jdbcTemplate.update(
                "UPDATE orders SET status = ? WHERE id = ? AND status = 'PENDING'", status, id);
    }
}