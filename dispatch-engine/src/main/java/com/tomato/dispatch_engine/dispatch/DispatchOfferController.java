package com.tomato.dispatch_engine.dispatch;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/riders")
@PreAuthorize("hasRole('RIDER')")
public class DispatchOfferController {

    private final DispatchOfferService offerService;

    public DispatchOfferController(
            DispatchOfferService offerService
    ) {
        this.offerService = offerService;
    }

    @GetMapping("/{id}/offers")
    public ResponseEntity<RiderOffersResponse>
    getOffers(

            @PathVariable("id")
            UUID riderId,

            @AuthenticationPrincipal
            Jwt jwt
    ) {

        UUID userId = UUID.fromString(
                jwt.getClaimAsString("user_id")
        );

        return ResponseEntity.ok(
                offerService.getOffers(
                        riderId,
                        userId
                )
        );
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    public ResponseEntity<OfferAcceptanceResponse>
    acceptOffer(

            @PathVariable("id")
            UUID riderId,

            @PathVariable("offerId")
            UUID offerId,

            @AuthenticationPrincipal
            Jwt jwt
    ) {

        UUID userId = UUID.fromString(
                jwt.getClaimAsString("user_id")
        );

        return ResponseEntity.ok(
                offerService.acceptOffer(
                        riderId,
                        offerId,
                        userId
                )
        );
    }
}