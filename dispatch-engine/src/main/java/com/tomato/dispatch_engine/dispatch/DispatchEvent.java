package com.tomato.dispatch_engine.dispatch;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record DispatchEvent(

        @JsonProperty("order_id")
        UUID orderId

) {}