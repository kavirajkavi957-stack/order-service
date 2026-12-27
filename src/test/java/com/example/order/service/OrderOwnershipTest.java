package com.example.order.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderOwnershipTest {

    private final OrderRepository repository = mock(OrderRepository.class);
    private final OrderController controller = new OrderController(null, repository, null, null);

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private int statusFor(String user, String role) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(user, "n/a", role));
        when(repository.findById(1L)).thenReturn(Optional.of(
                new Order(1L, 6L, 1, new BigDecimal("10.00"), "PENDING", "alice")));
        return controller.getById(1L).getStatusCode().value();
    }

    @Test
    void onlyOwnerOrAdminCanViewOrder() {
        assertEquals(200, statusFor("alice", "ROLE_USER"));
        assertEquals(404, statusFor("bob", "ROLE_USER"));
        assertEquals(200, statusFor("boss", "ROLE_ADMIN"));
    }
}
