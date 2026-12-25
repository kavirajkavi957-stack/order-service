package com.example.order.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderStatusListener {

    private static final Logger log = LoggerFactory.getLogger(OrderStatusListener.class);

    private final OrderRepository orderRepository;

    public OrderStatusListener(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @KafkaListener(topics = "payment-completed")
    public void onPaymentCompleted(String message) {
        update(message, "PAID");
    }

    @KafkaListener(topics = "payment-failed")
    public void onPaymentFailed(String message) {
        update(message, "PAYMENT_FAILED");
    }

    private void update(String message, String status) {
        long orderId = Long.parseLong(message.split(",")[0].trim());
        int rows = orderRepository.updateStatus(orderId, status);
        log.info("Order {} -> {} (rows updated: {})", orderId, status, rows);
    }
}