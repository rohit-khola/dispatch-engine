package com.tomato.dispatch_engine.order;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.tomato.dispatch_engine.order.record.Item;
import com.tomato.dispatch_engine.order.record.Location;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateOrderRequest (
        @NotNull
        @JsonProperty("restaurant_id")
        UUID restaurantId,

        @NotEmpty
        @Size(max = 100)
        List<@NotNull @Valid Item> items,

        @NotNull
        @Valid
        @JsonProperty("delivery_location")
        Location deliveryLocation
){}
