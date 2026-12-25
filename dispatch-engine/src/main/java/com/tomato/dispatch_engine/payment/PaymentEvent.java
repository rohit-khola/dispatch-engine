package com.tomato.dispatch_engine.payment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_events")
@Getter
@Setter
@NoArgsConstructor
public class PaymentEvent {

    @Id
    @Column(name = "event_id", length = 255)
    private String eventId;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "event_type",
            nullable = false, length = 100)
    private String eventType;

    @Column(nullable = false,
            precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @PrePersist
    public void onCreate() {
        receivedAt = Instant.now();
    }
}