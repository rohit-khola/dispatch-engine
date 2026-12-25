package com.tomato.dispatch_engine.order;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
public class OrderStateMachine {

    private static final Map<OrderStatus, Set<OrderStatus>>
            transitions = Map.of(

            OrderStatus.PLACED,
            Set.of(
                    OrderStatus.ACCEPTED,
                    OrderStatus.CANCELLED
            ),

            OrderStatus.ACCEPTED,
            Set.of(
                    OrderStatus.READY,
                    OrderStatus.CANCELLED
            ),

            OrderStatus.READY,
            Set.of(OrderStatus.PICKED_UP),

            OrderStatus.PICKED_UP,
            Set.of(OrderStatus.DELIVERED),

            OrderStatus.DELIVERED,
            Set.of(),

            OrderStatus.CANCELLED,
            Set.of()
    );

    public boolean isValidTransition(
            OrderStatus currentStatus,
            OrderStatus nextStatus
    ) {

        return transitions
                .getOrDefault(currentStatus, Set.of())
                .contains(nextStatus);
    }
}