package com.awesomepizza.dto;

import com.awesomepizza.domain.Order;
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

    public static OrderResponse from(Order order) {
        List<OrderItemResponse> orderItemResponses = order.getItems().stream()
                .map(OrderItemResponse::from)
                .toList();

        return new OrderResponse(
                orderItemResponses,
                order.getOrderStatus(),
                order.getTotalAmount(),
                order.getCustomerNote(),
                order.getOrderCode(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
