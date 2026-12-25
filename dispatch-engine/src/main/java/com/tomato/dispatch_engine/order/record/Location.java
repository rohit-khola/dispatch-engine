package com.tomato.dispatch_engine.order.record;

import jakarta.validation.constraints.NotNull;

public record Location(
        @NotNull
        Double latitude,

        @NotNull
        Double longitude
){}
