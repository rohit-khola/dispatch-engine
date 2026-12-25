package com.tomato.dispatch_engine.dispatch;

import com.tomato.dispatch_engine.order.OrderRepository;
import com.tomato.dispatch_engine.order.OrderStatus;
import com.tomato.dispatch_engine.restaurant.RestaurantRepository;
import com.tomato.dispatch_engine.location.RiderLocationService;

import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class DispatchService {

    private static final double SEARCH_RADIUS_KM = 5.0;

    private final OrderRepository orderRepository;

    private final RestaurantRepository restaurantRepository;

    private final RiderLocationService locationService;

    private final DispatchReservationService reservationService;

    private final DispatchOfferRepository offerRepository;

    public DispatchService(
            OrderRepository orderRepository,
            RestaurantRepository restaurantRepository,
            RiderLocationService locationService,
            DispatchReservationService reservationService,
            DispatchOfferRepository offerRepository
    ) {
        this.orderRepository = orderRepository;
        this.restaurantRepository = restaurantRepository;
        this.locationService = locationService;
        this.reservationService = reservationService;
        this.offerRepository = offerRepository;
    }

    public void dispatchOrder(UUID orderId) {

        // 1. Retrieve order

        var orderOptional =
                orderRepository.findById(orderId);

        if (orderOptional.isEmpty()) {
            return;
        }

        var order = orderOptional.get();

        // 2. Check eligibility

        if (order.getOrderStatus() != OrderStatus.READY ||
                order.getRiderId() != null) {
            return;
        }

        if (offerRepository.existsByOrderIdAndStatus(
                orderId,
                OfferStatus.PENDING
        )) {
            return;
        }

        // 3. Retrieve restaurant

        var restaurant = restaurantRepository
                .findById(order.getRestaurantId())
                .orElseThrow();

        // 4. Find nearest online riders

        var nearbyRiders =
                locationService.findNearbyRiders(
                        restaurant.getLatitude(),
                        restaurant.getLongitude(),
                        SEARCH_RADIUS_KM
                );

        // 5. Try candidates in distance order

        for (var rider : nearbyRiders) {

            boolean created =
                    reservationService.tryCreateOffer(
                            orderId,
                            rider.riderId()
                    );

            if (created) {

                System.out.println(
                        "Offer created for order: "
                                + orderId
                                + " Rider: "
                                + rider.riderId()
                                + " Distance: "
                                + rider.distanceKm()
                                + " km"
                );

                return;
            }
        }

        System.out.println(
                "No eligible rider for order: "
                        + orderId
        );
    }
}