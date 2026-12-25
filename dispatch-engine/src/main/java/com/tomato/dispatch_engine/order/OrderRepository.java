package com.tomato.dispatch_engine.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

@Repository
public interface OrderRepository extends JpaRepository<Order,UUID> {

    Optional<Order> findByCustomerIdAndIdempotencyKey(UUID customerID,String idempotencyKey);

    List<Order> findByCustomerId(UUID customerId);

    List<Order> findByRestaurantIdAndOrderStatus(UUID restaurantId,OrderStatus status);

    List<Order> findByRiderIdAndOrderStatus(UUID riderId,OrderStatus status);

    @Modifying
    @Query(value = """
    INSERT INTO orders (
        id,
        customer_id,
        restaurant_id,
        status,
        payment_status,
        total,
        delivery_latitude,
        delivery_longitude,
        idempotency_key,
        request_hash,
        created_at,
        updated_at
    )
    VALUES (
        :id,
        :customerId,
        :restaurantId,
        'PLACED',
        'PENDING',
        :total,
        :latitude,
        :longitude,
        :idempotencyKey,
        :requestHash,
        NOW(),
        NOW()
    )
    ON CONFLICT (customer_id, idempotency_key)
    DO NOTHING
    """, nativeQuery = true)
    int insertOrderIfAbsent(

            @Param("id") UUID id,

            @Param("customerId") UUID customerId,

            @Param("restaurantId") UUID restaurantId,

            @Param("total") BigDecimal total,

            @Param("latitude") double latitude,

            @Param("longitude") double longitude,

            @Param("idempotencyKey") String idempotencyKey,

            @Param("requestHash") String requestHash
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(
            @Param("id") UUID id
    );

    @Query(value = """
    SELECT o.id
    FROM orders o
    WHERE o.status = 'READY'
    AND o.rider_id IS NULL
    AND NOT EXISTS (
        SELECT 1
        FROM dispatch_offers d
        WHERE d.order_id = o.id
        AND d.status = 'PENDING'
    )
    ORDER BY o.created_at
    LIMIT 100
    """, nativeQuery = true)
    List<UUID> findOrdersWaitingForDispatch();
}
