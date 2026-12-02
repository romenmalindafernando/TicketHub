package com.example.ticketreservation.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import com.example.ticketreservation.dto.EventRequest;
import com.example.ticketreservation.model.Event;
import com.example.ticketreservation.service.EventService;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {

        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<List<Event>> findAll(
            @RequestParam(required = false)
            String keyword) {

        return ResponseEntity.ok(
            eventService.findAll(keyword)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Event> findById(
            @PathVariable String id) {

        return ResponseEntity.ok(
            eventService.findById(id)
        );
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ResponseEntity<Event> create(
            @Valid @RequestBody EventRequest request,
            Authentication authentication) {

        Event event = eventService.create(
            request,
            authentication.getName()
        );

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(event);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ResponseEntity<Event> update(
            @PathVariable String id,
            @Valid @RequestBody EventRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
            eventService.update(
                id,
                request,
                authentication.getName()
            )
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable String id,
            Authentication authentication) {

        eventService.delete(
            id,
            authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }
}