package com.example.order.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock
    private ProductClient productClient;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderEventPublisher eventPublisher;
    @Mock
    private CircuitBreakerFactory<?, ?> circuitBreakerFactory;
    @Mock
    private CircuitBreaker circuitBreaker;

    @InjectMocks
    private OrderController controller;

    private final Product laptop = new Product(6L, "Laptop", new BigDecimal("55000.00"), 10);

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() { org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(new org.springframework.security.authentication.TestingAuthenticationToken("admin", "n/a", "ROLE_ADMIN"));
        lenient().when(circuitBreakerFactory.create("productService")).thenReturn(circuitBreaker);
        // behave like a real circuit breaker: run the supplier, use the fallback on failure
        lenient().when(circuitBreaker.run(any(Supplier.class), any(Function.class))).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            Function<Throwable, ?> fallback = invocation.getArgument(1);
            try {
                return supplier.get();
            } catch (Exception e) {
                return fallback.apply(e);
            }
        });
    }

    // ---------- preview ----------

    @Test
    void previewReturns200WhenProductExists() {
        when(productClient.getProduct(6L)).thenReturn(Optional.of(laptop));

        ResponseEntity<Object> response = controller.preview(6L);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(laptop, response.getBody());
    }

    @Test
    void previewReturns404WhenProductMissing() {
        when(productClient.getProduct(999L)).thenReturn(Optional.empty());

        assertEquals(404, controller.preview(999L).getStatusCode().value());
    }

    @Test
    void previewReturns503WhenProductServiceFails() {
        when(productClient.getProduct(6L)).thenThrow(new RuntimeException("down"));

        assertEquals(503, controller.preview(6L).getStatusCode().value());
    }

    // ---------- create ----------

    @Test
    void createReturns400ForZeroQuantity() {
        ResponseEntity<Object> response = controller.create(new OrderRequest(6L, 0));

        assertEquals(400, response.getStatusCode().value());
        verifyNoInteractions(productClient);
    }

    @Test
    void createReturns400ForMissingProductId() {
        assertEquals(400, controller.create(new OrderRequest(null, 1)).getStatusCode().value());
    }

    @Test
    void createReturns404WhenProductDoesNotExist() {
        when(productClient.getProduct(9999L)).thenReturn(Optional.empty());

        ResponseEntity<Object> response = controller.create(new OrderRequest(9999L, 1));

        assertEquals(404, response.getStatusCode().value());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createReturns409WhenNotEnoughStock() {
        when(productClient.getProduct(6L)).thenReturn(Optional.of(laptop));

        ResponseEntity<Object> response = controller.create(new OrderRequest(6L, 999));

        assertEquals(409, response.getStatusCode().value());
        assertTrue(response.getBody().toString().contains("10"));
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void createReturns503AndSavesNothingWhenProductServiceIsDown() {
        when(productClient.getProduct(6L)).thenThrow(new RuntimeException("connection refused"));

        ResponseEntity<Object> response = controller.create(new OrderRequest(6L, 2));

        assertEquals(503, response.getStatusCode().value());
        verify(orderRepository, never()).save(any(Order.class));
        verify(eventPublisher, never()).publishOrderCreated(any(Order.class));
    }

    @Test
    void createSavesOrderPublishesEventAndReturns201() {
        Order saved = new Order(1L, 6L, 2, new BigDecimal("110000.00"), "CREATED");
        when(productClient.getProduct(6L)).thenReturn(Optional.of(laptop));
        when(orderRepository.save(any(Order.class))).thenReturn(saved);

        ResponseEntity<Object> response = controller.create(new OrderRequest(6L, 2));

        assertEquals(201, response.getStatusCode().value());
        assertEquals("/api/v1/orders/1", response.getHeaders().getLocation().toString());
        assertEquals(saved, response.getBody());

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertEquals(new BigDecimal("110000.00"), captor.getValue().totalPrice());
        assertEquals("PENDING", captor.getValue().status());
        verify(eventPublisher).publishOrderCreated(saved);
    }

    // ---------- read ----------

    @Test
    void getByIdReturnsOrder() {
        Order order = new Order(1L, 6L, 2, new BigDecimal("110000.00"), "CREATED");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        ResponseEntity<Order> response = controller.getById(1L);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(order, response.getBody());
    }

    @Test
    void getByIdReturns404WhenMissing() {
        when(orderRepository.findById(5L)).thenReturn(Optional.empty());

        ResponseEntity<Order> response = controller.getById(5L);

        assertEquals(404, response.getStatusCode().value());
        assertNull(response.getBody());
    }

    @Test
    void getAllReturnsOrdersFromRepository() {
        Order order = new Order(1L, 6L, 2, new BigDecimal("110000.00"), "CREATED");
        when(orderRepository.findAll()).thenReturn(List.of(order));

        assertEquals(List.of(order), controller.getAll());
    }
}