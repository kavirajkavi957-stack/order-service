package com.example.order.service;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder builder) {
        this.restClient = builder.baseUrl("http://product-service").build();
    }

    public Product getProduct(long id) {
        return restClient.get()
                .uri("/api/v1/products/{id}", id)
                .retrieve()
                .body(Product.class);
    }
}