package com.tomato.dispatch_engine.order;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<OrderResponse> createOrder(

            @RequestHeader("Idempotency-Key")
            String idempotencyKey,

            @Valid
            @RequestBody
            CreateOrderRequest request,

            @AuthenticationPrincipal
            Jwt jwt
    ) {

        UUID customerId = UUID.fromString(
                jwt.getClaimAsString("user_id")
        );

        return ResponseEntity.ok(
                orderService.createOrder(
                        customerId,
                        idempotencyKey,
                        request
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(

            @PathVariable("id")
            UUID orderId,

            @AuthenticationPrincipal
            Jwt jwt
    ) {

        UUID userId = UUID.fromString(
                jwt.getClaimAsString("user_id")
        );

        String role = jwt.getClaimAsString("role");

        return ResponseEntity.ok(
                orderService.getOrder(
                        orderId,
                        userId,
                        role
                )
        );
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("""
    hasAnyRole(
        'CUSTOMER',
        'RESTAURANT',
        'RIDER',
        'ADMIN'
    )
    """)
    public ResponseEntity<OrderResponse> updateOrderStatus(

            @PathVariable("id")
            UUID orderId,

            @Valid
            @RequestBody
            UpdateOrderStatusRequest request,

            @AuthenticationPrincipal
            Jwt jwt
    ) {

        UUID userId = UUID.fromString(
                jwt.getClaimAsString("user_id")
        );

        String role = jwt.getClaimAsString("role");

        return ResponseEntity.ok(

                orderService.updateOrderStatus(
                        orderId,
                        userId,
                        role,
                        request
                )
        );
    }
}