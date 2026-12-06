package com.awesomepizza.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PizzaRequest(
        @NotBlank
        String name,

        @Size(max = 256)
        String description,

        @NotNull
        @Positive
        BigDecimal price
) {
}
