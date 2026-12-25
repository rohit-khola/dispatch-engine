package com.tomato.dispatch_engine.dispatch;

import com.tomato.dispatch_engine.order.OrderRepository;
import com.tomato.dispatch_engine.order.OrderStatus;
import com.tomato.dispatch_engine.rider.RiderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
public class DispatchOfferService {

    private final DispatchOfferRepository offerRepository;

    private final OrderRepository orderRepository;

    private final RiderRepository riderRepository;

    public DispatchOfferService(
            DispatchOfferRepository offerRepository,
            OrderRepository orderRepository,
            RiderRepository riderRepository
    ) {
        this.offerRepository = offerRepository;
        this.orderRepository = orderRepository;
        this.riderRepository = riderRepository;
    }

    private void verifyRiderOwnership(
            UUID riderId,
            UUID userId
    ) {

        var rider = riderRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Rider profile not found"
                        )
                );

        if (!rider.getId().equals(riderId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid rider ownership"
            );
        }
    }

    @Transactional(readOnly = true)
    public RiderOffersResponse getOffers(
            UUID riderId,
            UUID userId
    ) {

        verifyRiderOwnership(riderId, userId);

        var offers = offerRepository
                .findByRiderIdAndStatusAndExpiresAtAfter(
                        riderId,
                        OfferStatus.PENDING,
                        Instant.now()
                );

        var response = offers.stream()
                .map(offer ->
                        new RiderOffersResponse.Offer(
                                offer.getId(),
                                offer.getOrderId()
                        )
                )
                .toList();

        return new RiderOffersResponse(response);
    }

    @Transactional
    public OfferAcceptanceResponse acceptOffer(
            UUID riderId,
            UUID offerId,
            UUID userId
    ) {

        // 1. Verify authenticated rider

        verifyRiderOwnership(riderId, userId);

        // 2. Retrieve order ID

        UUID orderId = offerRepository
                .findOrderIdByOfferId(offerId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Offer not found"
                        )
                );

        // 3. Lock order first

        var order = orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        // 4. Lock offer

        var offer = offerRepository
                .findByIdForUpdate(offerId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Offer not found"
                        )
                );

        // 5. Verify offer belongs to rider

        if (!offer.getRiderId().equals(riderId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Offer belongs to another rider"
            );
        }

        // 6. Handle repeated acceptance

        if (offer.getStatus() == OfferStatus.ACCEPTED
                && riderId.equals(order.getRiderId())) {

            return toResponse(offer);
        }

        // 7. Validate offer status

        if (offer.getStatus() != OfferStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Offer is no longer pending"
            );
        }

        // 8. Validate expiration

        Instant now = offerRepository.getDatabaseTime();

        if (!offer.getExpiresAt().isAfter(now)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Offer has expired"
            );
        }

        // 9. Validate order eligibility

        if (order.getOrderStatus() != OrderStatus.READY
                || order.getRiderId() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order is no longer available"
            );
        }

        // 10. Convert reservation into active order

        int updatedRows =
                riderRepository.acceptReservedSlot(
                        riderId
                );

        if (updatedRows != 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Rider reservation not available"
            );
        }

        // 11. Assign order to rider

        order.setRiderId(riderId);

        // 12. Mark offer accepted

        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setAcceptedAt(now);

        offerRepository.flush();

        return toResponse(offer);
    }

    private OfferAcceptanceResponse toResponse(
            DispatchOffer offer
    ) {

        return new OfferAcceptanceResponse(
                offer.getId(),
                offer.getOrderId(),
                offer.getRiderId(),
                offer.getStatus()
        );
    }
}