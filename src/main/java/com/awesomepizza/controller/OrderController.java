package com.awesomepizza.controller;

import com.awesomepizza.domain.OrderStatus;
import com.awesomepizza.dto.OrderRequest;
import com.awesomepizza.dto.OrderResponse;
import com.awesomepizza.dto.UpdateOrderStatusRequest;
import com.awesomepizza.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getOrders(@RequestParam(required = false) OrderStatus status) {
        List<OrderResponse> orderResponses = orderService.getOrders(status);
        return ResponseEntity.ok(orderResponses);
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@RequestBody @Valid OrderRequest request) {
        OrderResponse response = orderService.createOrder(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{orderCode}").buildAndExpand(response.orderCode()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{orderCode}")
    public ResponseEntity<OrderResponse> getOrderByOrderCode(@PathVariable(name = "orderCode") String orderCode) {
        OrderResponse response = orderService.getOrderByCode(orderCode);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{orderCode}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(@PathVariable(name = "orderCode") String orderCode, @RequestBody @Valid UpdateOrderStatusRequest request) {
        OrderResponse response = orderService.updateOrderStatus(orderCode, request);
        return ResponseEntity.ok(response);
    }
}
