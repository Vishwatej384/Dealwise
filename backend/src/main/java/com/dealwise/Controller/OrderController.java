package com.dealwise.controller;

import com.dealwise.security.JwtService;
import com.dealwise.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders;
    private final JwtService tokens;

    public OrderController(OrderService orders, JwtService tokens) {
        this.orders = orders;
        this.tokens = tokens;
    }

    @GetMapping
    public List<OrderService.Receipt> history(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return orders.history(tokens.userId(authorization));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderService.Receipt checkout(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "Idempotency-Key", required = false) UUID requestId,
            @RequestBody List<OrderService.Purchase> purchases) {
        int userId = tokens.userId(authorization);
        UUID id = requestId == null ? UUID.randomUUID() : requestId;
        var existing = orders.receipt(userId, id.toString());
        if (existing != null) return replay(existing, purchases);
        try {
            return orders.checkout(userId, id, purchases);
        } catch (DuplicateKeyException conflict) {
            existing = orders.receipt(userId, id.toString());
            if (existing != null) return replay(existing, purchases);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Checkout request ID is already in use.");
        }
    }

    private OrderService.Receipt replay(OrderService.Receipt receipt, List<OrderService.Purchase> purchases) {
        var original = receipt.items().stream()
                .map(item -> new OrderService.Purchase(item.dealId(), item.quantity())).toList();
        if (purchases == null || purchases.size() != original.size() || !original.containsAll(purchases)
                || !purchases.containsAll(original)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Checkout request changed after submission.");
        }
        return receipt;
    }
}
