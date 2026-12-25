package com.tomato.dispatch_engine.dispatch;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DispatchOfferRepository
        extends JpaRepository<DispatchOffer, UUID> {

    boolean existsByOrderIdAndStatus(
            UUID orderId,
            OfferStatus status
    );

    boolean existsByOrderIdAndRiderId(
            UUID orderId,
            UUID riderId
    );

    List<DispatchOffer>
    findByRiderIdAndStatusAndExpiresAtAfter(
            UUID riderId,
            OfferStatus status,
            Instant now
    );

    List<DispatchOffer> findByOrderId(
            UUID orderId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT d
        FROM DispatchOffer d
        WHERE d.id = :id
        """)
    Optional<DispatchOffer> findByIdForUpdate(
            @Param("id") UUID id
    );

    @Query("""
    SELECT d.orderId
    FROM DispatchOffer d
    WHERE d.id = :offerId
    """)
    Optional<UUID> findOrderIdByOfferId(
            @Param("offerId") UUID offerId
    );

    @Query(value = """
    SELECT id
    FROM dispatch_offers
    WHERE status = 'PENDING'
    AND expires_at <= clock_timestamp()
    ORDER BY expires_at
    LIMIT 100
    """, nativeQuery = true)
    List<UUID> findExpiredOfferIds();


    @Query(value = """
    SELECT clock_timestamp()
    """, nativeQuery = true)
    Instant getDatabaseTime();


    boolean existsByOrderIdAndRiderIdAndCreatedAtAfter(
            UUID orderId,
            UUID riderId,
            Instant createdAt
    );
}