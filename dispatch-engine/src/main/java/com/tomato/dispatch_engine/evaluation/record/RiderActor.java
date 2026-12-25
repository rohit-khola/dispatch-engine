package com.tomato.dispatch_engine.evaluation.record;

import java.util.UUID;

public record RiderActor (
        UUID id,
        String token,
        int capacity
){}
