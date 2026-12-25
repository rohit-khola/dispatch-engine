package com.tomato.dispatch_engine.tracking;

import com.tomato.dispatch_engine.order.OrderStatus;

import jakarta.annotation.PreDestroy;

import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

@RestController
@RequestMapping("/api/orders")
public class TrackingController {

    private final TrackingService trackingService;

    private final ScheduledThreadPoolExecutor executor =
            new ScheduledThreadPoolExecutor(8);

    public TrackingController(
            TrackingService trackingService
    ) {
        this.trackingService = trackingService;
        executor.setRemoveOnCancelPolicy(true);
    }

    @GetMapping(
            value = "/{id}/track",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public SseEmitter track(

            @PathVariable("id")
            UUID orderId,

            @AuthenticationPrincipal
            Jwt jwt
    ) {

        UUID userId = UUID.fromString(
                jwt.getClaimAsString("user_id")
        );

        String role = jwt.getClaimAsString("role");

        // Verify ownership before opening stream
        TrackingResponse initial =
                trackingService.getTracking(
                        orderId, userId, role
                );

        SseEmitter emitter = new SseEmitter(300_000L);

        AtomicReference<ScheduledFuture<?>> task =
                new AtomicReference<>();

        Runnable cleanup = () -> {

            var future = task.get();

            if (future != null) {
                future.cancel(false);
            }
        };

        emitter.onCompletion(cleanup);

        emitter.onTimeout(() -> {
            cleanup.run();
            emitter.complete();
        });

        emitter.onError(error -> cleanup.run());

        try {

            emitter.send(
                    SseEmitter.event()
                            .name("tracking")
                            .data(initial)
            );

        } catch (Exception e) {

            emitter.completeWithError(e);
            return emitter;
        }

        if (isTerminal(initial.status())) {
            emitter.complete();
            return emitter;
        }

        task.set(executor.scheduleWithFixedDelay(() -> {

            try {

                TrackingResponse response =
                        trackingService.getTracking(
                                orderId,
                                userId,
                                role
                        );

                emitter.send(
                        SseEmitter.event()
                                .name("tracking")
                                .data(response)
                );

                if (isTerminal(response.status())) {
                    cleanup.run();
                    emitter.complete();
                }

            } catch (Exception e) {

                cleanup.run();
                emitter.completeWithError(e);
            }

        }, 5, 5, TimeUnit.SECONDS));

        return emitter;
    }

    private boolean isTerminal(OrderStatus status) {

        return status == OrderStatus.DELIVERED
                || status == OrderStatus.CANCELLED;
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }
}