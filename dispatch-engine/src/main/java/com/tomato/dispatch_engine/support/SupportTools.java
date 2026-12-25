package com.tomato.dispatch_engine.support;

import com.tomato.dispatch_engine.order.OrderRepository;
import com.tomato.dispatch_engine.dispatch.DispatchOfferRepository;
import com.tomato.dispatch_engine.dispatch.OfferStatus;
import com.tomato.dispatch_engine.tracking.TrackingService;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SupportTools {

    private final OrderRepository orderRepository;
    private final DispatchOfferRepository offerRepository;
    private final TrackingService trackingService;

    public SupportTools(
            OrderRepository orderRepository,
            DispatchOfferRepository offerRepository,
            TrackingService trackingService
    ) {
        this.orderRepository = orderRepository;
        this.offerRepository = offerRepository;
        this.trackingService = trackingService;
    }

    public Map<String, Object> getOrderDetails(
            UUID orderId,
            UUID userId,
            String role
    ) {

        // Tracking service also verifies ownership
        var tracking = trackingService.getTracking(
                orderId, userId, role
        );

        var order = orderRepository.findById(orderId)
                .orElseThrow();

        var offers = offerRepository.findByOrderId(orderId);

        long expiredOffers = offers.stream()
                .filter(o ->
                        o.getStatus() == OfferStatus.EXPIRED)
                .count();

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("order_id", orderId);
        result.put("status", order.getOrderStatus());
        result.put("payment_status", order.getPaymentStatus());
        result.put("rider_id", order.getRiderId());
        result.put("total", order.getTotal());
        result.put("created_at", order.getCreatedAt());
        result.put("updated_at", order.getUpdatedAt());

        result.put("rider_online", tracking.online());
        result.put("rider_lat", tracking.lat());
        result.put("rider_lng", tracking.lng());
        result.put("eta_minutes", tracking.etaMinutes());
        result.put("expired_offers", expiredOffers);

        result.put(
                "dispatch_history",
                offers.stream()
                        .map(o -> Map.of(
                                "status", o.getStatus().name(),
                                "created_at",
                                o.getCreatedAt().toString()
                        ))
                        .toList()
        );

        result.put(
                "delay_reason",
                classifyDelay(result)
        );

        return result;
    }

    public String classifyDelay(Map<String, Object> data) {

        String status = data.get("status").toString();

        String payment =
                data.get("payment_status").toString();

        if ("DELIVERED".equals(status)) {
            return "DELIVERED";
        }

        if ("CANCELLED".equals(status)) {
            return "CANCELLED";
        }

        if ("PENDING".equals(payment)) {
            return "PAYMENT_PENDING";
        }

        if ("PLACED".equals(status)) {
            return "RESTAURANT_ACCEPTANCE_PENDING";
        }

        if ("ACCEPTED".equals(status)) {
            return "FOOD_PREPARATION";
        }

        if ("READY".equals(status)
                && data.get("rider_id") == null) {

            long expired = ((Number)
                    data.get("expired_offers")).longValue();

            return expired > 0
                    ? "RIDER_OFFER_TIMEOUT"
                    : "WAITING_FOR_RIDER";
        }

        if (!Boolean.TRUE.equals(
                data.get("rider_online"))) {

            return "RIDER_LOCATION_UNAVAILABLE";
        }

        if ("READY".equals(status)) {
            return "WAITING_FOR_PICKUP";
        }

        if ("PICKED_UP".equals(status)) {
            return "DELIVERY_IN_PROGRESS";
        }

        return "UNKNOWN";
    }
}