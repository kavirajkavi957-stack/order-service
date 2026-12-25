package com.example.order.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ProductClientTest {

    private MockRestServiceServer server;
    private ProductClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new ProductClient(builder);
    }

    @Test
    void returnsProductWhenServiceAnswers200() {
        server.expect(requestTo("http://product-service/api/v1/products/6"))
                .andRespond(withSuccess(
                        "{\"id\":6,\"name\":\"Laptop\",\"price\":55000.00,\"stock\":10}",
                        MediaType.APPLICATION_JSON));

        Optional<Product> product = client.getProduct(6L);

        assertTrue(product.isPresent());
        assertEquals("Laptop", product.get().name());
        assertEquals(10, product.get().stock());
        assertEquals(0, new BigDecimal("55000").compareTo(product.get().price()));
        server.verify();
    }

    @Test
    void returnsEmptyWhenServiceAnswers404() {
        server.expect(requestTo("http://product-service/api/v1/products/999"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertTrue(client.getProduct(999L).isEmpty());
        server.verify();
    }
}