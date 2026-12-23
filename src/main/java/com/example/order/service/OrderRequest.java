package com.example.order.service;

public record OrderRequest(Long productId, Integer quantity) {
}