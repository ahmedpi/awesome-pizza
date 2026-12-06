package com.awesomepizza.dto;

import com.awesomepizza.domain.Pizza;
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
    public static PizzaResponse from(Pizza pizza) {
        return new PizzaResponse(
                pizza.getId(),
                pizza.getName(),
                pizza.getDescription(),
                pizza.getPrice(),
                pizza.isAvailable()
        );
    }
}
