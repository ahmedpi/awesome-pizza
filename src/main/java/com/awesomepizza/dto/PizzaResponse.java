package com.awesomepizza.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record PizzaResponse(
        UUID id,
        String name,
        String description,
        BigDecimal price,
        boolean available
) {
}
