package com.tomato.dispatch_engine.payment;

import com.tomato.dispatch_engine.order.Order;
import com.tomato.dispatch_engine.order.OrderRepository;
import com.tomato.dispatch_engine.order.OrderStatus;
import com.tomato.dispatch_engine.order.PaymentStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentService {

    private final PaymentEventRepository paymentEventRepository;

    private final OrderRepository orderRepository;

    public PaymentService(
            PaymentEventRepository paymentEventRepository,
            OrderRepository orderRepository
    ) {
        this.paymentEventRepository = paymentEventRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public void processPayment(
            PaymentWebhookRequest request
    ) {

        if (!"payment.succeeded".equals(request.type())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported payment event type"
            );
        }

        Order order = orderRepository
                .findByIdForUpdate(
                        request.data().orderId()
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        if (order.getTotal().compareTo(
                request.data().amount()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount does not match order total"
            );
        }

        int inserted =
                paymentEventRepository.insertEventIfAbsent(
                        request.id(),
                        order.getId(),
                        request.type(),
                        request.data().amount()
                );

        if (inserted == 0) {

            PaymentEvent existingEvent =
                    paymentEventRepository
                            .findById(request.id())
                            .orElseThrow();

            boolean sameEvent =
                    existingEvent.getOrderId()
                            .equals(order.getId()) &&

                            existingEvent.getEventType()
                                    .equals(request.type()) &&

                            existingEvent.getAmount()
                                    .compareTo(
                                            request.data().amount()
                                    ) == 0;

            if (!sameEvent) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment event ID already used"
                );
            }

            return;
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return;
        }

        if (order.getOrderStatus() == OrderStatus.CANCELLED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot process payment for cancelled order"
            );
        }

        order.setPaymentStatus(PaymentStatus.PAID);
    }
}