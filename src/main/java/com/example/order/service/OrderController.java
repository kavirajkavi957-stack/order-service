package com.example.order.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final ProductClient productClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public OrderController(ProductClient productClient,
                           CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.productClient = productClient;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    @GetMapping("/preview/{productId}")
    public ResponseEntity<Object> preview(@PathVariable long productId) {
        CircuitBreaker circuitBreaker = circuitBreakerFactory.create("productService");

        return circuitBreaker.run(
                () -> {
                    Optional<Product> product = productClient.getProduct(productId);
                    if (product.isPresent()) {
                        return ResponseEntity.ok((Object) product.get());
                    }
                    return ResponseEntity.notFound().build();
                },
                throwable -> {
                    log.warn("FALLBACK because: {}", throwable.toString());
                    return ResponseEntity.status(503).body((Object) Map.of(
                            "message", "Product service is unavailable right now. Please try again shortly."));
                });
    }
}