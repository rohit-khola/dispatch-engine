package com.tomato.dispatch_engine.dispatch;

import com.tomato.dispatch_engine.config.RabbitMQConfig;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

@Component
public class DispatchConsumer {

    private final DispatchService dispatchService;

    private final ObjectMapper objectMapper;

    public DispatchConsumer(
            DispatchService dispatchService,
            ObjectMapper objectMapper
    ) {
        this.dispatchService = dispatchService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(
            queues = RabbitMQConfig.DISPATCH_QUEUE
    )
    public void consume(String message) {

        DispatchEvent event;

        try {

            event = objectMapper.readValue(
                    message,
                    DispatchEvent.class
            );

            if (event == null || event.orderId() == null) {
                throw new IllegalArgumentException(
                        "Missing order ID"
                );
            }

        } catch (Exception exception) {

            throw new AmqpRejectAndDontRequeueException(
                    "Invalid dispatch message",
                    exception
            );
        }

        dispatchService.dispatchOrder(
                event.orderId()
        );
    }
}