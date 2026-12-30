package com.example.order.service;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.web.client.RestClient;

import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ConfigurationTest {

    @Test
    void restClientBuilderIsCreated() {
        RestClient.Builder builder = new RestClientConfig().restClientBuilder();

        assertNotNull(builder);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void circuitBreakerDefaultsAreConfigured() {
        Resilience4JCircuitBreakerFactory factory = mock(Resilience4JCircuitBreakerFactory.class);
        Customizer<Resilience4JCircuitBreakerFactory> customizer = new CircuitBreakerSettings().defaultCustomizer();

        customizer.customize(factory);

        ArgumentCaptor<Function> captor = ArgumentCaptor.forClass(Function.class);
        verify(factory).configureDefault(captor.capture());
        assertNotNull(captor.getValue().apply("productService"));
    }
}