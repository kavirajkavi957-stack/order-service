package com.example.order.service;

import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderEventPublisher {

    public static final String TOPIC = "order-created";
    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderEventPublisher(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Bean
    public NewTopic orderCreatedTopic() {
        return TopicBuilder.name(TOPIC).partitions(1).replicas(1).build();
    }

    public void publishOrderCreated(Order order) {
        String message = order.id() + "," + order.productId() + "," + order.quantity() + "," + order.totalPrice().toPlainString();
        try {
            kafkaTemplate.send(TOPIC, String.valueOf(order.id()), message);
            log.info("Published order-created event: {}", message);
        } catch (Exception e) {
            log.error("Could not publish order-created event for order {}: {}", order.id(), e.toString());
        }
    }
}