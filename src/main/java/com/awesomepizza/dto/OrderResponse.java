package com.awesomepizza.dto;

import com.awesomepizza.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        List<OrderItemResponse> items,
        OrderStatus status,
        BigDecimal totalAmount,
        String customerNote,
        String orderCode,
        Instant createdAt,
        Instant updatedAt
) {
}
