package com.example.order.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OrderStatusListenerTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderStatusListener listener;

    @Test
    void paymentCompletedMarksOrderPaid() {
        listener.onPaymentCompleted("7,6,1,55000.00");

        verify(orderRepository).updateStatus(7L, "PAID");
    }

    @Test
    void paymentFailedMarksOrderPaymentFailed() {
        listener.onPaymentFailed("8,6,2,110000.00");

        verify(orderRepository).updateStatus(8L, "PAYMENT_FAILED");
    }
}