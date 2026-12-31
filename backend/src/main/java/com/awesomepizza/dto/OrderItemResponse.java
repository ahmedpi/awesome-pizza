package com.awesomepizza.dto;

import com.awesomepizza.domain.OrderItem;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        @NotNull
        UUID pizzaId,
        @NotNull
        String pizzaName,
        @NotNull
        int quantity,
        @NotNull
        BigDecimal unitPrice,
        @NotNull
        BigDecimal subtotal
) {
    public static OrderItemResponse from(OrderItem orderItem) {
        return new OrderItemResponse(
                orderItem.getPizza().getId(),
                orderItem.getPizza().getName(),
                orderItem.getQuantity(),
                orderItem.getUnitPrice(),
                orderItem.getSubtotal()
        );
    }
}
