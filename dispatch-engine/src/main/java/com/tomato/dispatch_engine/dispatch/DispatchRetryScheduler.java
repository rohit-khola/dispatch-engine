package com.tomato.dispatch_engine.dispatch;

import com.tomato.dispatch_engine.order.OrderRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DispatchRetryScheduler {

    private final OrderRepository orderRepository;

    private final DispatchService dispatchService;

    public DispatchRetryScheduler(
            OrderRepository orderRepository,
            DispatchService dispatchService
    ) {
        this.orderRepository = orderRepository;
        this.dispatchService = dispatchService;
    }

    @Scheduled(fixedDelay = 5000)
    public void retryWaitingOrders() {

        var orderIds =
                orderRepository.findOrdersWaitingForDispatch();

        for (var orderId : orderIds) {

            try {

                dispatchService.dispatchOrder(orderId);

            } catch (Exception exception) {

                System.err.println(
                        "Dispatch retry failed for order: "
                                + orderId
                                + " Reason: "
                                + exception.getMessage()
                );
            }
        }
    }
}