package com.example.order.service;

import java.math.BigDecimal;

public record Order(Long id, Long productId, int quantity, BigDecimal totalPrice, String status) {
}