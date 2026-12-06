package com.awesomepizza.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OrderRequest(
        @NotEmpty(message = "Order must contain at least one item")
        @Valid
        List<@NotNull @Valid OrderItemRequest> items,

        @Size(max = 256)
        String customerNote
) {
}
