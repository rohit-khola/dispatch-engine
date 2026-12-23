package com.tomato.dispatch_engine.restaurant;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "restaurants")
@Getter
@Setter
public class Restaurant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false,length = 150)
    private String name;

    @Column(name = "user_id",nullable = false,unique = true)
    private UUID userId;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "created_at",nullable = false,updatable = false)
    private Instant created_at;

    @PrePersist
    public void prePersist()
    {
        if(this.created_at == null) this.created_at = Instant.now();
    }
}
