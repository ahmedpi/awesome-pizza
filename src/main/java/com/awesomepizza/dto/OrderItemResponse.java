package com.awesomepizza.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        UUID pizzaId,
        String pizzaName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal
) {
}
