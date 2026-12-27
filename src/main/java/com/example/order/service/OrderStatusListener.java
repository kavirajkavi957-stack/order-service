package com.example.order.service;

import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderStatusListener {

    private static final Logger log = LoggerFactory.getLogger(OrderStatusListener.class);

    private final OrderRepository orderRepository;

    public OrderStatusListener(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Bean
    public NewTopic stockRejectedTopic() {
        return TopicBuilder.name("stock-rejected").partitions(1).replicas(1).build();
    }

    @KafkaListener(topics = "payment-completed")
    public void onPaymentCompleted(String message) {
        update(message, "PAID");
    }

    @KafkaListener(topics = "payment-failed")
    public void onPaymentFailed(String message) {
        update(message, "PAYMENT_FAILED");
    }

    @KafkaListener(topics = "stock-rejected")
    public void onStockRejected(String message) {
        update(message, "STOCK_REJECTED");
    }

    private void update(String message, String status) {
        long orderId = Long.parseLong(message.split(",")[0].trim());
        int rows = orderRepository.updateStatus(orderId, status);
        log.info("Order {} -> {} (rows updated: {})", orderId, status, rows);
    }
}