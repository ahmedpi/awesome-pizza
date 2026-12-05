package com.awesomepizza.dto;

import com.awesomepizza.domain.Order;
import com.awesomepizza.domain.OrderItem;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        UUID pizzaId,
        String pizzaName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal
) {
    public static OrderItemResponse from(OrderItem orderItem){
        return new OrderItemResponse(
                orderItem.getPizza().getId(),
                orderItem.getPizza().getName(),
                orderItem.getQuantity(),
                orderItem.getUnitPrice(),
                orderItem.getSubtotal()
        );
    }
}
