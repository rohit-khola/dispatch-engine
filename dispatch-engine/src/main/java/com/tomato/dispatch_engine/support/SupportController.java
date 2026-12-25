package com.tomato.dispatch_engine.support;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final SupportService supportService;

    public SupportController(
            SupportService supportService
    ) {
        this.supportService = supportService;
    }

    @PostMapping("/ask")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<SupportResponse> ask(

            @Valid @RequestBody SupportRequest request,

            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID userId = UUID.fromString(
                jwt.getClaimAsString("user_id")
        );

        String role = jwt.getClaimAsString("role");

        return ResponseEntity.ok(
                supportService.ask(
                        request,
                        userId,
                        role
                )
        );
    }
}