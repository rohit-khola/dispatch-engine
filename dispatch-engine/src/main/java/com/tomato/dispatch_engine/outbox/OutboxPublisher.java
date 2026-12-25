package com.tomato.dispatch_engine.outbox;

import com.tomato.dispatch_engine.config.RabbitMQConfig;

import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Service
public class OutboxPublisher {

    private final OutboxEventRepository repository;

    private final RabbitTemplate rabbitTemplate;

    public OutboxPublisher(
            OutboxEventRepository repository,
            RabbitTemplate rabbitTemplate
    ) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Transactional
    public boolean publishNextEvent() {

        var events =
                repository.findNextUnpublishedEvent();

        if (events.isEmpty()) {
            return false;
        }

        OutboxEvent event = events.getFirst();

        try {

            if (!"ORDER_READY".equals(
                    event.getEventType()
            )) {
                throw new IllegalStateException(
                        "Unsupported event type"
                );
            }

            CorrelationData correlationData =
                    new CorrelationData(
                            event.getId().toString()
                    );

            rabbitTemplate.convertAndSend(

                    RabbitMQConfig.DISPATCH_EXCHANGE,

                    RabbitMQConfig.ORDER_READY_ROUTING_KEY,

                    event.getPayload(),

                    message -> {

                        message.getMessageProperties()
                                .setMessageId(
                                        event.getId().toString()
                                );

                        message.getMessageProperties()
                                .setDeliveryMode(
                                        MessageDeliveryMode.PERSISTENT
                                );

                        return message;
                    },

                    correlationData
            );

            var confirmation = correlationData
                    .getFuture()
                    .get(5, TimeUnit.SECONDS);

            if (!confirmation.isAck() ||
                    correlationData.getReturned() != null) {

                throw new IllegalStateException(
                        "RabbitMQ publication failed"
                );
            }

            event.setPublishedAt(Instant.now());

            return true;

        } catch (Exception exception) {

            event.setRetryCount(
                    event.getRetryCount() + 1
            );

            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            System.err.println(
                    "Failed to publish event: "
                            + event.getId()
                            + " Reason: "
                            + exception.getMessage()
            );

            return false;
        }
    }
}