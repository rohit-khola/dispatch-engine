package com.tomato.dispatch_engine.rider;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "riders")
@Getter
@Setter
public class Rider {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id",nullable = false,unique = true)
    private UUID userId;

    @Column(name = "capacity",nullable = false)
    private int capacity = 2;

    @Column(name = "active_orders",nullable = false)
    private int activeOrders = 0;

    @Column(name = "reserved_slots",nullable = false)
    private int reservedSlots = 0;

    @Column(name = "created_at",nullable = false,updatable = false)
    private Instant created_at;

    @PrePersist
    public void prePersist()
    {
        if(this.created_at == null) this.created_at = Instant.now();
    }

    public int getAvailabelCapacity()
    {
        return this.capacity - this.activeOrders - this.reservedSlots;
    }
}
