package com.awesomepizza.dto;

import com.awesomepizza.domain.Pizza;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record PizzaResponse(
        @NotNull
        UUID id,
        @NotNull
        String name,
        String description,
        @NotNull
        BigDecimal price,
        @NotNull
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
