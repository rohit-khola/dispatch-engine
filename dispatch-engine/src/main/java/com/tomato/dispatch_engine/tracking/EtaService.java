package com.tomato.dispatch_engine.tracking;

import org.springframework.stereotype.Service;

@Service
public class EtaService {

    private static final double EARTH_RADIUS = 6371.0;

    private static final double SPEED_KMPH = 25.0;

    private static final double ROAD_FACTOR = 1.3;

    public double distance(
            double lat1,
            double lng1,
            double lat2,
            double lng2
    ) {

        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);

        double a =
                Math.sin(dLat / 2) * Math.sin(dLat / 2)
                        + Math.cos(Math.toRadians(lat1))
                        * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLng / 2)
                        * Math.sin(dLng / 2);

        a = Math.max(0, Math.min(1, a));

        return EARTH_RADIUS * 2 *
                Math.atan2(
                        Math.sqrt(a),
                        Math.sqrt(1 - a)
                );
    }

    public long calculateEta(double distanceKm) {

        return (long) Math.ceil(
                distanceKm * ROAD_FACTOR
                        / SPEED_KMPH * 60
        );
    }
}