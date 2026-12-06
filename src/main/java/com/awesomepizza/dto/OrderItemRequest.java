package com.awesomepizza.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record OrderItemRequest(
        @NotNull
        UUID pizzaId,

        @NotNull
        @Positive
        Integer quantity
) {
}
