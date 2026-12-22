package com.example.webapp.controller;

import com.example.webapp.CustomerEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/customers")
public class CustomerEventsController {

    private final CustomerEventPublisher customerEventPublisher;

    public CustomerEventsController(CustomerEventPublisher customerEventPublisher) {
        this.customerEventPublisher = customerEventPublisher;
    }

    @GetMapping(path = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribeToCustomerEvents() {
        return customerEventPublisher.subscribe();
    }
}
