package com.tomato.dispatch_engine.dispatch;

import com.tomato.dispatch_engine.order.OrderRepository;
import com.tomato.dispatch_engine.order.OrderStatus;
import com.tomato.dispatch_engine.rider.RiderRepository;
import com.tomato.dispatch_engine.location.RiderLocationService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class DispatchReservationService {

    private final OrderRepository orderRepository;

    private final RiderRepository riderRepository;

    private final DispatchOfferRepository offerRepository;

    private final RiderLocationService locationService;

    public DispatchReservationService(
            OrderRepository orderRepository,
            RiderRepository riderRepository,
            DispatchOfferRepository offerRepository,
            RiderLocationService locationService
    ) {
        this.orderRepository = orderRepository;
        this.riderRepository = riderRepository;
        this.offerRepository = offerRepository;
        this.locationService = locationService;
    }

    @Transactional
    public boolean tryCreateOffer(
            UUID orderId,
            UUID riderId
    ) {

        // 1. Lock the order

        var orderOptional =
                orderRepository.findByIdForUpdate(orderId);

        if (orderOptional.isEmpty()) {
            return false;
        }

        var order = orderOptional.get();

        // 2. Check order eligibility

        if (order.getOrderStatus() != OrderStatus.READY) {
            return false;
        }

        if (order.getRiderId() != null) {
            return false;
        }

        // 3. Prevent multiple pending offers

        if (offerRepository.existsByOrderIdAndStatus(
                orderId,
                OfferStatus.PENDING
        )) {
            return false;
        }

        // 4. Avoid previously offered riders

        if (offerRepository
                .existsByOrderIdAndRiderIdAndCreatedAtAfter(
                        orderId,
                        riderId,
                        offerRepository.getDatabaseTime()
                                .minusSeconds(120)
                )) {

            return false;
        }

        // 5. Verify rider is still online

        if (!locationService.isOnline(riderId)) {
            return false;
        }

        // 6. Atomically reserve rider capacity

        int updatedRows =
                riderRepository.reserveSlot(riderId);

        if (updatedRows == 0) {
            return false;
        }

        // 7. Create dispatch offer

        Instant now = offerRepository.getDatabaseTime();

        DispatchOffer offer = new DispatchOffer();

        offer.setOrderId(orderId);
        offer.setRiderId(riderId);
        offer.setStatus(OfferStatus.PENDING);
        offer.setCreatedAt(now);
        offer.setExpiresAt(now.plusSeconds(30));

        offerRepository.saveAndFlush(offer);

        return true;
    }
}