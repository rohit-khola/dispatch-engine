package com.tomato.dispatch_engine.order;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomato.dispatch_engine.order.record.Item;
import com.tomato.dispatch_engine.order.record.Location;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse (
    UUID id,

    @JsonProperty("customer_id")
    UUID customerId,

    @JsonProperty("restaurant_id")
    UUID restaurantId,

    @JsonProperty("rider_id")
    UUID riderId,

    OrderStatus status,

    @JsonProperty("payment_status")
    PaymentStatus paymentStatus,

    BigDecimal total,

    List<Item> items,

    @JsonProperty("delivery_location")
    Location deliveryLocation,

    @JsonProperty("created_at")
    Instant createdAt,

    @JsonProperty("updated_at")
    Instant updatedAt
){}
