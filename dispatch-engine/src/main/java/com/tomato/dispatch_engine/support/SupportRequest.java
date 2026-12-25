package com.tomato.dispatch_engine.support;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.util.UUID;

public record SupportRequest(

        @NotNull
        @JsonProperty("order_id")
        UUID orderId,

        @NotBlank
        @Size(max = 1000)
        String question

) {}