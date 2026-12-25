package com.tomato.dispatch_engine.order;

import com.tomato.dispatch_engine.order.record.Item;
import com.tomato.dispatch_engine.order.record.Location;
import com.tomato.dispatch_engine.restaurant.RestaurantRepository;
import com.tomato.dispatch_engine.rider.RiderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import com.tomato.dispatch_engine.outbox.OutboxService;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final RestaurantRepository restaurantRepository;
    private final RiderRepository riderRepository;

    private final OrderStateMachine orderStateMachine;

    private final OutboxService outboxService;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            RestaurantRepository restaurantRepository,
            RiderRepository riderRepository,
            OrderStateMachine orderStateMachine,
            OutboxService outboxService
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.restaurantRepository = restaurantRepository;
        this.riderRepository = riderRepository;
        this.orderStateMachine = orderStateMachine;
        this.outboxService = outboxService;
    }

    @Transactional
    public OrderResponse createOrder(
            UUID customerId,
            String idempotencyKey,
            CreateOrderRequest request
    ) {

        validateIdempotencyKey(idempotencyKey);

        validateLocation(
                request.deliveryLocation().latitude(),
                request.deliveryLocation().longitude()
        );

        BigDecimal total = calculateTotal(request);

        String requestHash = generateRequestHash(request);

        Optional<Order> existingOrder =
                orderRepository.findByCustomerIdAndIdempotencyKey(
                        customerId,
                        idempotencyKey
                );

        if (existingOrder.isPresent()) {
            return handleExistingOrder(
                    existingOrder.get(),
                    requestHash
            );
        }

        if (!restaurantRepository.existsById(
                request.restaurantId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Restaurant not found"
            );
        }

        UUID orderId = UUID.randomUUID();

        int inserted = orderRepository.insertOrderIfAbsent(
                orderId,
                customerId,
                request.restaurantId(),
                total,
                request.deliveryLocation().latitude(),
                request.deliveryLocation().longitude(),
                idempotencyKey,
                requestHash
        );

        if (inserted == 0) {

            Order order = orderRepository
                    .findByCustomerIdAndIdempotencyKey(
                            customerId,
                            idempotencyKey
                    )
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.INTERNAL_SERVER_ERROR,
                                    "Unable to retrieve existing order"
                            )
                    );

            return handleExistingOrder(order, requestHash);
        }

        List<OrderItem> orderItems = new ArrayList<>();

        for (Item item : request.items()) {

            OrderItem orderItem = new OrderItem();

            orderItem.setOrderId(orderId);
            orderItem.setName(item.name().trim());
            orderItem.setQuantity(item.quantity());
            orderItem.setUnitPrice(item.price());

            orderItems.add(orderItem);
        }

        orderItemRepository.saveAll(orderItems);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Unable to retrieve created order"
                        )
                );

        return toResponse(order, orderItems);
    }

    private OrderResponse handleExistingOrder(
            Order order,
            String requestHash
    ) {

        if (!order.getRequestHash().equals(requestHash)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Idempotency key already used with a different request"
            );
        }

        List<OrderItem> items =
                orderItemRepository.findByOrderId(order.getId());

        return toResponse(order, items);
    }

    private BigDecimal calculateTotal(
            CreateOrderRequest request
    ) {

        BigDecimal total = BigDecimal.ZERO;

        for (Item item : request.items()) {

            BigDecimal itemTotal = item.price().multiply(
                    BigDecimal.valueOf(item.quantity())
            );

            total = total.add(itemTotal);
        }

        if (total.compareTo(
                new BigDecimal("9999999999.99")) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order total exceeds maximum allowed amount"
            );
        }

        return total;
    }

    private void validateLocation(
            Double latitude,
            Double longitude
    ) {

        if (latitude == null ||
                longitude == null ||
                !Double.isFinite(latitude) ||
                !Double.isFinite(longitude) ||
                latitude < -90 ||
                latitude > 90 ||
                longitude < -180 ||
                longitude > 180) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid delivery location"
            );
        }
    }

    private void validateIdempotencyKey(String key) {

        if (key == null ||
                key.isBlank() ||
                key.length() > 255) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid Idempotency-Key"
            );
        }
    }

    private String generateRequestHash(
            CreateOrderRequest request
    ) {

        StringBuilder data = new StringBuilder();

        data.append(request.restaurantId())
                .append("|");

        data.append(request.deliveryLocation().latitude())
                .append("|");

        data.append(request.deliveryLocation().longitude())
                .append("|");

        for (Item item : request.items()) {

            String name = item.name().trim();

            data.append(name.length())
                    .append(":")
                    .append(name)
                    .append("|")
                    .append(item.quantity())
                    .append("|")
                    .append(
                            item.price()
                                    .stripTrailingZeros()
                                    .toPlainString()
                    )
                    .append("|");
        }

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    data.toString().getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "SHA-256 unavailable", e
            );
        }
    }

    private OrderResponse toResponse(
            Order order,
            List<OrderItem> items
    ) {

        List<Item> responseItems =
                items.stream()
                        .map(item ->
                                new Item(
                                        item.getName(),
                                        item.getQuantity(),
                                        item.getUnitPrice()
                                )
                        )
                        .toList();

        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getRestaurantId(),
                order.getRiderId(),
                order.getOrderStatus(),
                order.getPaymentStatus(),
                order.getTotal(),
                responseItems,
                new Location(
                        order.getDeliveryLatitude(),
                        order.getDeliveryLongitude()
                ),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(
            UUID orderId,
            UUID userId,
            String role
    ) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        boolean allowed = switch (role) {

            case "CUSTOMER" ->
                    order.getCustomerId().equals(userId);

            case "RESTAURANT" ->
                    restaurantRepository.findByUserId(userId)
                            .map(restaurant ->
                                    restaurant.getId().equals(
                                            order.getRestaurantId()
                                    )
                            )
                            .orElse(false);

            case "RIDER" ->
                    riderRepository.findByUserId(userId)
                            .map(rider ->
                                    rider.getId().equals(
                                            order.getRiderId()
                                    )
                            )
                            .orElse(false);

            case "ADMIN" -> true;

            default -> false;
        };

        if (!allowed) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access this order"
            );
        }

        return toResponse(
                order,
                orderItemRepository.findByOrderId(orderId)
        );
    }

    private void verifyOwnership(
            Order order,
            UUID userId,
            String role
    ) {

        boolean authorized = switch (role) {

            case "CUSTOMER" ->
                    order.getCustomerId().equals(userId);

            case "RESTAURANT" ->
                    restaurantRepository
                            .findByUserId(userId)
                            .map(restaurant ->
                                    restaurant.getId().equals(
                                            order.getRestaurantId()
                                    )
                            )
                            .orElse(false);

            case "RIDER" ->
                    riderRepository
                            .findByUserId(userId)
                            .map(rider ->
                                    rider.getId().equals(
                                            order.getRiderId()
                                    )
                            )
                            .orElse(false);

            case "ADMIN" -> true;

            default -> false;
        };

        if (!authorized) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this order"
            );
        }
    }

    private void verifyTransitionPermission(
            OrderStatus currentStatus,
            OrderStatus nextStatus,
            String role
    ) {

        boolean allowed = switch (nextStatus) {

            case ACCEPTED, READY ->
                    role.equals("RESTAURANT");

            case PICKED_UP, DELIVERED ->
                    role.equals("RIDER");

            case CANCELLED -> {

                if (role.equals("ADMIN")) {
                    yield true;
                }

                if (currentStatus == OrderStatus.PLACED) {
                    yield role.equals("CUSTOMER");
                }

                if (currentStatus == OrderStatus.ACCEPTED) {
                    yield role.equals("RESTAURANT");
                }

                yield false;
            }

            case PLACED -> false;
        };

        if (!allowed) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your role cannot perform this status transition"
            );
        }
    }

    private void verifyRepeatedStatusPermission(
            OrderStatus status,
            String role
    ) {

        boolean allowed = switch (status) {

            case ACCEPTED, READY ->
                    role.equals("RESTAURANT");

            case PICKED_UP, DELIVERED ->
                    role.equals("RIDER");

            case CANCELLED ->
                    role.equals("CUSTOMER") ||
                            role.equals("RESTAURANT") ||
                            role.equals("ADMIN");

            case PLACED -> false;
        };

        if (!allowed) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot perform this operation"
            );
        }
    }

    @Transactional
    public OrderResponse updateOrderStatus(
            UUID orderId,
            UUID userId,
            String role,
            UpdateOrderStatusRequest request
    ) {

        // 1. Lock the order

        Order order = orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        // 2. Verify ownership

        verifyOwnership(order, userId, role);

        OrderStatus currentStatus = order.getOrderStatus();

        OrderStatus nextStatus = request.status();

        // 3. Handle repeated status requests

        if (currentStatus == nextStatus) {

            verifyRepeatedStatusPermission(
                    nextStatus,
                    role
            );

            return toResponse(
                    order,
                    orderItemRepository.findByOrderId(orderId)
            );
        }

        // 4. Verify state transition

        if (!orderStateMachine.isValidTransition(
                currentStatus,
                nextStatus
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid status transition from "
                            + currentStatus
                            + " to "
                            + nextStatus
            );
        }

        // 5. Verify role permissions

        verifyTransitionPermission(
                currentStatus,
                nextStatus,
                role
        );

        // 6. Payment validation

        if (nextStatus == OrderStatus.ACCEPTED &&
                order.getPaymentStatus() != PaymentStatus.PAID) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment must be completed before acceptance"
            );
        }

        // 7. Rider assignment validation

        if ((nextStatus == OrderStatus.PICKED_UP ||
                nextStatus == OrderStatus.DELIVERED)
                && order.getRiderId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No rider assigned to this order"
            );
        }

        // 8. Update order status

        order.setOrderStatus(nextStatus);

        // 9. Create dispatch event

        if (nextStatus == OrderStatus.READY) {

            outboxService.createOrderReadyEvent(
                    order.getId()
            );
        }

        // 10. Release rider capacity

        if (nextStatus == OrderStatus.DELIVERED) {

            int updated = riderRepository.releaseActiveOrder(
                    order.getRiderId()
            );

            if (updated != 1) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Unable to release rider capacity"
                );
            }
        }

        // 11. Flush changes before building response

        orderRepository.flush();

        return toResponse(
                order,
                orderItemRepository.findByOrderId(orderId)
        );
    }
}
