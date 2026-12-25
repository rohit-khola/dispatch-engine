package com.tomato.dispatch_engine.evaluation;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomato.dispatch_engine.evaluation.record.Location;
import jakarta.validation.constraints.*;
import jakarta.validation.constraints.NotNull;

public record EvalRequest (

        @NotNull
        @Min(0)
        @Max(1000)
        int riders,

        @NotNull
        @Min(0)
        @Max(1000)
        int restaurants,

        @NotNull
        @Min(0)
        @Max(1000)
        int customers,
        Location near,

        @JsonProperty("rider_capacity")
        @Min(1)
        int riderCapacity
){}
