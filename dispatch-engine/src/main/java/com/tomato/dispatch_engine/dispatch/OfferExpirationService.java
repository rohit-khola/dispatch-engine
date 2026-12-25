package com.tomato.dispatch_engine.dispatch;

import com.tomato.dispatch_engine.order.OrderRepository;
import com.tomato.dispatch_engine.rider.RiderRepository;
import com.tomato.dispatch_engine.outbox.OutboxService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OfferExpirationService {

    private final DispatchOfferRepository offerRepository;
    private final OrderRepository orderRepository;
    private final RiderRepository riderRepository;
    private final OutboxService outboxService;

    public OfferExpirationService(
            DispatchOfferRepository offerRepository,
            OrderRepository orderRepository,
            RiderRepository riderRepository,
            OutboxService outboxService
    ) {
        this.offerRepository = offerRepository;
        this.orderRepository = orderRepository;
        this.riderRepository = riderRepository;
        this.outboxService = outboxService;
    }

    @Transactional
    public void expireOffer(UUID offerId) {

        var orderIdOptional =
                offerRepository.findOrderIdByOfferId(offerId);

        if (orderIdOptional.isEmpty()) {
            return;
        }

        UUID orderId = orderIdOptional.get();

        // Lock order first
        var order = orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow();

        // Lock offer second
        var offer = offerRepository
                .findByIdForUpdate(offerId)
                .orElseThrow();

        if (offer.getStatus() != OfferStatus.PENDING) {
            return;
        }

        if (offer.getExpiresAt().isAfter(
                offerRepository.getDatabaseTime())) {
            return;
        }

        int updated = riderRepository.releaseReservedSlot(
                offer.getRiderId()
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Reserved capacity not found"
            );
        }

        offer.setStatus(OfferStatus.EXPIRED);

        // Publish another dispatch event through outbox
        if (order.getRiderId() == null &&
                order.getOrderStatus() ==
                        com.tomato.dispatch_engine.order.OrderStatus.READY) {

            outboxService.createOrderReadyEvent(orderId);
        }

        offerRepository.flush();
    }
}