package com.tomato.dispatch_engine.location;

import com.tomato.dispatch_engine.rider.RiderRepository;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.geo.Point;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.domain.geo.GeoReference;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class RiderLocationService {

    private static final String GEO_KEY =
            "riders:locations";

    private static final String HEARTBEAT_PREFIX =
            "riders:heartbeat:";

    private static final Duration HEARTBEAT_TTL =
            Duration.ofSeconds(60);

    private final StringRedisTemplate redisTemplate;

    private final RiderRepository riderRepository;

    public RiderLocationService(
            StringRedisTemplate redisTemplate,
            RiderRepository riderRepository
    ) {
        this.redisTemplate = redisTemplate;
        this.riderRepository = riderRepository;
    }

    public RiderLocationResponse updateLocation(
            UUID riderId,
            UUID userId,
            RiderLocationRequest request
    ) {

        // 1. Verify rider ownership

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
                    "Cannot update another rider's location"
            );
        }

        // 2. Validate coordinates

        if (!Double.isFinite(request.lat()) ||
                !Double.isFinite(request.lng())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid coordinates"
            );
        }

        Instant now = Instant.now();

        // 3. Store location in Redis GEO

        redisTemplate.opsForGeo().add(
                GEO_KEY,
                new Point(
                        request.lng(),
                        request.lat()
                ),
                riderId.toString()
        );

        // 4. Refresh heartbeat

        redisTemplate.opsForValue().set(
                HEARTBEAT_PREFIX + riderId,
                now.toString(),
                HEARTBEAT_TTL
        );

        // 5. Return response

        return new RiderLocationResponse(
                riderId,
                request.lat(),
                request.lng(),
                now,
                true
        );
    }

    public boolean isOnline(UUID riderId) {

        return Boolean.TRUE.equals(
                redisTemplate.hasKey(
                        HEARTBEAT_PREFIX + riderId
                )
        );
    }

    public List<NearbyRider> findNearbyRiders(
            double latitude,
            double longitude,
            double radiusKm
    ) {

        var results = redisTemplate.opsForGeo().search(

                GEO_KEY,

                GeoReference.fromCoordinate(
                        longitude,
                        latitude
                ),

                new Distance(
                        radiusKm,
                        Metrics.KILOMETERS
                ),

                RedisGeoCommands.GeoSearchCommandArgs
                        .newGeoSearchArgs()
                        .includeDistance()
                        .sortAscending()
        );

        List<NearbyRider> nearbyRiders =
                new ArrayList<>();

        if (results == null) {
            return nearbyRiders;
        }

        for (var result : results) {

            UUID riderId = UUID.fromString(
                    result.getContent().getName()
            );

            if (!isOnline(riderId)) {
                continue;
            }

            nearbyRiders.add(
                    new NearbyRider(
                            riderId,
                            result.getDistance().getValue()
                    )
            );
        }

        return nearbyRiders;
    }

    public RiderLocationResponse getLocation(UUID riderId) {

        String heartbeat = redisTemplate.opsForValue()
                .get(HEARTBEAT_PREFIX + riderId);

        if (heartbeat == null) {
            return null;
        }

        var positions = redisTemplate.opsForGeo()
                .position(GEO_KEY, riderId.toString());

        if (positions == null || positions.isEmpty()
                || positions.getFirst() == null) {
            return null;
        }

        var point = positions.getFirst();

        return new RiderLocationResponse(
                riderId,
                point.getY(),
                point.getX(),
                Instant.parse(heartbeat),
                true
        );
    }
}