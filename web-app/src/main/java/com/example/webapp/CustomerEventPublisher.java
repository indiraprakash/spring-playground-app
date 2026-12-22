package com.example.webapp;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Component
public class CustomerEventPublisher {

    private static final String CUSTOMER_CHANGED_EVENT = "customer-changed";

    private final Set<SseEmitter> emitters = ConcurrentHashMap.newKeySet();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> {
            emitters.remove(emitter);
            emitter.complete();
        });
        emitter.onError(error -> emitters.remove(emitter));
        sendCustomerChanged(emitter);
        return emitter;
    }

    public void publishCustomerChanged() {
        emitters.forEach(this::sendCustomerChanged);
    }

    @Scheduled(fixedRateString = "${app.customers.events.heartbeat-interval:PT20S}")
    public void sendHeartbeats() {
        emitters.forEach(emitter -> send(emitter, SseEmitter.event().comment("keepalive")));
    }

    @EventListener(ContextClosedEvent.class)
    void completeEmitters() {
        emitters.forEach(SseEmitter::complete);
        emitters.clear();
    }

    private void sendCustomerChanged(SseEmitter emitter) {
        send(
                emitter,
                SseEmitter.event()
                        .name(CUSTOMER_CHANGED_EVENT)
                        .data("refresh")
        );
    }

    private void send(SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IOException exception) {
            emitters.remove(emitter);
            emitter.completeWithError(exception);
        } catch (IllegalStateException exception) {
            emitters.remove(emitter);
        }
    }
}
