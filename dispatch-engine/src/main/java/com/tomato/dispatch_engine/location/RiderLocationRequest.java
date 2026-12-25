package com.tomato.dispatch_engine.location;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;

public record RiderLocationRequest(

        @NotNull
        @DecimalMin("-85.05112878")
        @DecimalMax("85.05112878")
        Double lat,

        @NotNull
        @DecimalMin("-180.0")
        @DecimalMax("180.0")
        Double lng

) {}