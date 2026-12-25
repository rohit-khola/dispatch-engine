package com.tomato.dispatch_engine.location;

import java.util.UUID;

public record NearbyRider(

        UUID riderId,

        double distanceKm

) {}