package com.example.order.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final ProductClient productClient;
    private final OrderRepository orderRepository;
    private final OrderEventPublisher eventPublisher;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public OrderController(ProductClient productClient,
                           OrderRepository orderRepository,
                           OrderEventPublisher eventPublisher,
                           CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.productClient = productClient;
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    // Looks up a product through the circuit breaker. Returns null when the fallback fires.
    private Optional<Product> fetchProduct(long productId) {
        CircuitBreaker circuitBreaker = circuitBreakerFactory.create("productService");
        return circuitBreaker.run(
                () -> productClient.getProduct(productId),
                throwable -> {
                    log.warn("FALLBACK because: {}", throwable.toString());
                    return null;
                });
    }

    private ResponseEntity<Object> unavailable() {
        return ResponseEntity.status(503).body(Map.of(
                "message", "Product service is unavailable right now. Please try again shortly."));
    }

    @GetMapping("/preview/{productId}")
    public ResponseEntity<Object> preview(@PathVariable long productId) {
        Optional<Product> product = fetchProduct(productId);
        if (product == null) {
            return unavailable();
        }
        if (product.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(product.get());
    }

    @PostMapping
    public ResponseEntity<Object> create(@RequestBody OrderRequest request) {
        if (request.productId() == null || request.productId() <= 0
                || request.quantity() == null || request.quantity() <= 0) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "productId and quantity must be positive numbers."));
        }

        Optional<Product> found = fetchProduct(request.productId());
        if (found == null) {
            return unavailable();
        }
        if (found.isEmpty()) {
            return ResponseEntity.status(404).body(Map.of(
                    "message", "Product " + request.productId() + " does not exist."));
        }

        Product product = found.get();
        if (product.stock() < request.quantity()) {
            return ResponseEntity.status(409).body(Map.of(
                    "message", "Not enough stock. Available: " + product.stock()));
        }

        BigDecimal total = product.price().multiply(BigDecimal.valueOf(request.quantity()));
        Order saved = orderRepository.save(
                new Order(null, product.id(), request.quantity(), total, "PENDING", currentUser()));

        eventPublisher.publishOrderCreated(saved);

        return ResponseEntity
                .created(URI.create("/api/v1/orders/" + saved.id()))
                .body(saved);
    }

    private static org.springframework.security.core.Authentication auth() {
        return org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
    }

    private String currentUser() {
        return auth() == null ? null : auth().getName();
    }

    private boolean canView(Order order) {
        if (auth() == null) {
            return false;
        }
        boolean admin = auth().getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return admin || auth().getName().equals(order.createdBy());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getById(@PathVariable long id) {
        return orderRepository.findById(id)
                .filter(this::canView).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Order> getAll() {
        return orderRepository.findAll();
    }
}