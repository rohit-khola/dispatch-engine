package com.tomato.dispatch_engine.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "customer_id",nullable = false)
    private UUID customerId;

    @Column(name = "restaurant_id",nullable = false)
    private UUID restaurantId;

    @Column(name = "rider_id")
    private UUID riderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status",nullable = false)
    private OrderStatus orderStatus =OrderStatus.PLACED;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status",nullable = false)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(nullable = false,precision = 12,scale = 2)
    private BigDecimal total;

    @Column(name = "idempotency_key",nullable = false,length = 255)
    private String idempotencyKey;

    @Column(name = "request_hash",nullable = false,length = 64)
    private String requestHash;

    @Column(name = "delivery_longitude",nullable = false)
    private double deliveryLongitude;

    @Column(name = "delivery_latitude",nullable = false)
    private double deliveryLatitude;

    @Column(name = "created_at",nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at",nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate()
    {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate()
    {
        this.updatedAt = Instant.now();
    }
}
