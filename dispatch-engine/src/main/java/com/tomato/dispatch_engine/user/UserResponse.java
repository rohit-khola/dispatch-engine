package com.tomato.dispatch_engine.user;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String name,
    String email,
    Role role,
    Instant createdAt
){}
