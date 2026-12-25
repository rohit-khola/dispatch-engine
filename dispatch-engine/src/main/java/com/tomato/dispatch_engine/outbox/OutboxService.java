package com.tomato.dispatch_engine.outbox;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OutboxService {

    private final OutboxEventRepository outboxRepository;

    public OutboxService(
            OutboxEventRepository outboxRepository
    ) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void createOrderReadyEvent(UUID orderId) {

        OutboxEvent event = new OutboxEvent();

        event.setAggregateId(orderId);

        event.setEventType("ORDER_READY");

        event.setPayload(
                """
                {"order_id":"%s"}
                """.formatted(orderId)
        );

        outboxRepository.save(event);
    }
}