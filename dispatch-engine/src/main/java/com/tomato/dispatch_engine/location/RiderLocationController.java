package com.tomato.dispatch_engine.location;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/riders")
public class RiderLocationController {

    private final RiderLocationService locationService;

    public RiderLocationController(
            RiderLocationService locationService
    ) {
        this.locationService = locationService;
    }

    @PostMapping("/{id}/location")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderLocationResponse>
    updateLocation(

            @PathVariable("id")
            UUID riderId,

            @Valid
            @RequestBody
            RiderLocationRequest request,

            @AuthenticationPrincipal
            Jwt jwt
    ) {

        UUID userId = UUID.fromString(
                jwt.getClaimAsString("user_id")
        );

        return ResponseEntity.ok(
                locationService.updateLocation(
                        riderId,
                        userId,
                        request
                )
        );
    }
}