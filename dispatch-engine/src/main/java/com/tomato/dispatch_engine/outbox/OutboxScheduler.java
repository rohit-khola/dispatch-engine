package com.tomato.dispatch_engine.outbox;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxScheduler {

    private final OutboxPublisher publisher;

    public OutboxScheduler(
            OutboxPublisher publisher
    ) {
        this.publisher = publisher;
    }

    @Scheduled(fixedDelay = 1000)
    public void publishPendingEvents() {

        for (int i = 0; i < 100; i++) {

            boolean published =
                    publisher.publishNextEvent();

            if (!published) {
                break;
            }
        }
    }
}