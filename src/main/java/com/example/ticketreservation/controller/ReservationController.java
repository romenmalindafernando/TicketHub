package com.example.ticketreservation.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import com.example.ticketreservation.dto.ReservationRequest;
import com.example.ticketreservation.dto.ReservationUpdateRequest;
import com.example.ticketreservation.model.Reservation;
import com.example.ticketreservation.service.ReservationService;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(
            ReservationService reservationService) {

        this.reservationService = reservationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Reservation> create(
            @Valid @RequestBody ReservationRequest request,
            Authentication authentication) {

        Reservation reservation =
            reservationService.create(
                request,
                authentication.getName()
            );

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(reservation);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<Reservation>> findMyReservations(
            Authentication authentication) {

        return ResponseEntity.ok(
            reservationService.findMyReservations(
                authentication.getName()
            )
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ResponseEntity<List<Reservation>> findAll(
            Authentication authentication) {

        return ResponseEntity.ok(
            reservationService.findAll(
                authentication.getName()
            )
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<Reservation> update(
            @PathVariable String id,
            @Valid @RequestBody
                ReservationUpdateRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
            reservationService.update(
                id,
                request,
                authentication.getName()
            )
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<Void> cancel(
            @PathVariable String id,
            Authentication authentication) {

        reservationService.cancel(
            id,
            authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }
}