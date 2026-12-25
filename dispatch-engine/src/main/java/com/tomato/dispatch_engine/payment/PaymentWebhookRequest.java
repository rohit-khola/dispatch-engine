package com.tomato.dispatch_engine.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentWebhookRequest(

        @NotBlank
        @Size(max = 255)
        String id,

        @NotBlank
        @Size(max = 100)
        String type,

        @NotNull
        @Valid
        Data data

) {

    public record Data(

            @NotNull
            @JsonProperty("order_id")
            UUID orderId,

            @NotNull
            @DecimalMin("0.00")
            @Digits(integer = 10, fraction = 2)
            BigDecimal amount

    ) {}
}