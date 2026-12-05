package com.dealwise.controller;

import com.dealwise.security.JwtService;
import com.dealwise.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
            @RequestBody List<OrderService.Purchase> purchases) {
        return orders.checkout(tokens.userId(authorization), purchases);
    }
}
