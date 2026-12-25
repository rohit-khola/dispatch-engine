package com.tomato.dispatch_engine.tracking;

import com.tomato.dispatch_engine.order.OrderRepository;
import com.tomato.dispatch_engine.order.OrderStatus;
import com.tomato.dispatch_engine.restaurant.RestaurantRepository;
import com.tomato.dispatch_engine.location.RiderLocationService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
public class TrackingService {

    private final OrderRepository orderRepository;

    private final RestaurantRepository restaurantRepository;

    private final RiderLocationService locationService;

    private final EtaService etaService;

    public TrackingService(
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository,
            RiderLocationService locationService,
            EtaService etaService
    ) {
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.locationService = locationService;
        this.etaService = etaService;
    }

    public TrackingResponse getTracking(
            UUID orderId,
            UUID userId,
            String role
    ) {

        var order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        if (!"ADMIN".equals(role)
                && !order.getCustomerId().equals(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied"
            );
        }

        UUID riderId = order.getRiderId();

        if (order.getOrderStatus() == OrderStatus.DELIVERED
                || order.getOrderStatus() == OrderStatus.CANCELLED) {

            return new TrackingResponse(
                    orderId,
                    order.getOrderStatus(),
                    riderId,
                    null,
                    null,
                    false,
                    order.getOrderStatus() == OrderStatus.DELIVERED
                            ? 0L : null,
                    Instant.now()
            );
        }

        if (riderId == null) {

            return new TrackingResponse(
                    orderId,
                    order.getOrderStatus(),
                    null,
                    null,
                    null,
                    false,
                    null,
                    Instant.now()
            );
        }

        var location = locationService.getLocation(riderId);

        if (location == null) {

            return new TrackingResponse(
                    orderId,
                    order.getOrderStatus(),
                    riderId,
                    null,
                    null,
                    false,
                    null,
                    Instant.now()
            );
        }

        double distance;

        if (order.getOrderStatus() == OrderStatus.PICKED_UP) {

            distance = etaService.distance(
                    location.lat(),
                    location.lng(),
                    order.getDeliveryLatitude(),
                    order.getDeliveryLongitude()
            );

        } else {

            var restaurant = restaurantRepository
                    .findById(order.getRestaurantId())
                    .orElseThrow();

            double first = etaService.distance(
                    location.lat(),
                    location.lng(),
                    restaurant.getLatitude(),
                    restaurant.getLongitude()
            );

            double second = etaService.distance(
                    restaurant.getLatitude(),
                    restaurant.getLongitude(),
                    order.getDeliveryLatitude(),
                    order.getDeliveryLongitude()
            );

            distance = first + second;
        }

        long eta = etaService.calculateEta(distance);

        if (order.getOrderStatus() != OrderStatus.PICKED_UP) {
            eta += 2;
        }

        return new TrackingResponse(
                orderId,
                order.getOrderStatus(),
                riderId,
                location.lat(),
                location.lng(),
                true,
                eta,
                location.updatedAt()
        );
    }
}