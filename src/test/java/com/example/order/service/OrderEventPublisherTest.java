package com.example.order.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderEventPublisherTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    private OrderEventPublisher publisher;

    private final Order order = new Order(7L, 6L, 2, new BigDecimal("110000.00"), "CREATED");

    @Test
    void publishesOrderIdProductIdAndQuantity() {
        publisher.publishOrderCreated(order);

        verify(kafkaTemplate).send("order-created", "7", "7,6,2,110000.00");
    }

    @Test
    void kafkaFailureDoesNotBreakTheCaller() {
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("kafka down"));

        assertDoesNotThrow(() -> publisher.publishOrderCreated(order));
    }

    @Test
    void topicIsNamedOrderCreated() {
        assertEquals("order-created", publisher.orderCreatedTopic().name());
    }
}