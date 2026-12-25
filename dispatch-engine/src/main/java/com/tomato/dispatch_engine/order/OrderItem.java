package com.tomato.dispatch_engine.order;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_id",nullable = false)
    private UUID orderId;

    @Column(nullable = false,length = 150)
    private String name;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price",nullable = false,precision = 12,scale = 2)
    private BigDecimal unitPrice;


}
