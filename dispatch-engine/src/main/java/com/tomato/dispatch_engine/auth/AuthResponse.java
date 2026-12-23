package com.tomato.dispatch_engine.auth;

import com.tomato.dispatch_engine.user.Role;

import java.util.UUID;

public record AuthResponse (
        UUID id,
        String token,
        Role role
){}
