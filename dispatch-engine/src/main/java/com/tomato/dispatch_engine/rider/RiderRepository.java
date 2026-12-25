package com.tomato.dispatch_engine.rider;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RiderRepository extends JpaRepository<Rider, UUID> {

    Optional<Rider> findByUserId(UUID user_id);

    boolean existsByUserId(UUID user_id);

    @Modifying
    @Query(value = """
    UPDATE riders
    SET active_orders = active_orders - 1
    WHERE id = :riderId
    AND active_orders > 0
    """, nativeQuery = true)
    int releaseActiveOrder(
            @Param("riderId") UUID riderId
    );

    @Modifying
    @Query(value = """
    UPDATE riders
    SET reserved_slots = reserved_slots + 1
    WHERE id = :riderId
    AND active_orders + reserved_slots < capacity
    """, nativeQuery = true)
    int reserveSlot(
            @Param("riderId") UUID riderId
    );

    @Modifying
    @Query(value = """
    UPDATE riders
    SET reserved_slots = reserved_slots - 1,
        active_orders = active_orders + 1
    WHERE id = :riderId
    AND reserved_slots > 0
    """, nativeQuery = true)
    int acceptReservedSlot(
            @Param("riderId") UUID riderId
    );

    @Modifying
    @Query(value = """
    UPDATE riders
    SET reserved_slots = reserved_slots - 1
    WHERE id = :riderId
    AND reserved_slots > 0
    """, nativeQuery = true)
    int releaseReservedSlot(
            @Param("riderId") UUID riderId
    );
}
