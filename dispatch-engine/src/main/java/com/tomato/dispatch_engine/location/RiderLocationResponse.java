package com.tomato.dispatch_engine.location;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record RiderLocationResponse(

        @JsonProperty("rider_id")
        UUID riderId,

        double lat,

        double lng,

        @JsonProperty("updated_at")
        Instant updatedAt,

        boolean online

) {}