package com.tomato.dispatch_engine.tracking;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomato.dispatch_engine.order.OrderStatus;

import java.time.Instant;
import java.util.UUID;

public record TrackingResponse(

        @JsonProperty("order_id")
        UUID orderId,

        OrderStatus status,

        @JsonProperty("rider_id")
        UUID riderId,

        Double lat,

        Double lng,

        boolean online,

        @JsonProperty("eta_minutes")
        Long etaMinutes,

        @JsonProperty("updated_at")
        Instant updatedAt

) {}