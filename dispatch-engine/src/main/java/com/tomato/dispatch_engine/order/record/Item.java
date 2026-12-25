package com.tomato.dispatch_engine.order.record;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record Item(
        @NotBlank
        @Size(max = 150)
        String name,

        @Min(1)
        @Max(1000)
        int quantity,

        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal price
){}
