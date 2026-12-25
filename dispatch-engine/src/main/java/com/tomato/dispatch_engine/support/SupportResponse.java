package com.tomato.dispatch_engine.support;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record SupportResponse(

        @JsonProperty("order_id")
        UUID orderId,

        String answer,

        @JsonProperty("delay_reason")
        String delayReason

) {}