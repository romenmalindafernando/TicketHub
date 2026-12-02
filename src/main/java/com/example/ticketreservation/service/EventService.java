package com.example.ticketreservation.service;

import java.util.List;
import com.example.ticketreservation.config.BookingLock;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.ticketreservation.dto.EventRequest;
import com.example.ticketreservation.exception.ApiException;
import com.example.ticketreservation.model.Event;
import com.example.ticketreservation.model.Role;
import com.example.ticketreservation.model.User;
import com.example.ticketreservation.repository.EventRepository;
import com.example.ticketreservation.repository.ReservationRepository;

@Service
public class EventService {

    private final EventRepository eventRepository;

    private final ReservationRepository reservationRepository;

    private final AuthService authService;

    public EventService(
            EventRepository eventRepository,
            ReservationRepository reservationRepository,
            AuthService authService) {

        this.eventRepository = eventRepository;
        this.reservationRepository = reservationRepository;
        this.authService = authService;
    }

    public List<Event> findAll(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            return eventRepository.findAll();
        }

        String search = keyword.trim();

        return eventRepository
            .findByNameContainingIgnoreCaseOrVenueContainingIgnoreCase(
                search, search
            );
    }

    public Event findById(String id) {

        return eventRepository.findById(id)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "Event not found"
            ));
    }

    public Event create(
            EventRequest request,
            String username) {

        User user = authService.getCurrentUser(username);

        if (user.role != Role.ADMIN
                && user.role != Role.ORGANIZER) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Only administrators and organizers can create events"
            );
        }

        Event event = new Event();

        event.name = request.name().trim();

        event.description = request.description();

        event.venue = request.venue().trim();

        event.eventDate = request.eventDate();

        event.price = request.price();

        event.totalSeats = request.totalSeats();

        event.availableSeats = request.totalSeats();

        event.organizerUsername = username;

        return eventRepository.save(event);
    }

    public Event update(
            String id,
            EventRequest request,
            String username) {
        synchronized (BookingLock.LOCK) {

        Event event = findById(id);

        User user = authService.getCurrentUser(username);

        checkOwnership(event, user);

        int reservedSeats =
            event.totalSeats - event.availableSeats;

        if (request.totalSeats() < reservedSeats) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "Capacity cannot be lower than reserved seats"
            );
        }

        event.name = request.name().trim();

        event.description = request.description();

        event.venue = request.venue().trim();

        event.eventDate = request.eventDate();

        event.price = request.price();

        event.totalSeats = request.totalSeats();

        event.availableSeats =
            request.totalSeats() - reservedSeats;

        return eventRepository.save(event);
        }
    }

    public void delete(
            String id,
            String username) {
        synchronized (BookingLock.LOCK) {

        User user = authService.getCurrentUser(username);

        if (user.role != Role.ADMIN) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Only administrators can delete events"
            );
        }

        Event event = findById(id);

        if (reservationRepository.existsByEventId(id)) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "Cannot delete an event with reservation records"
            );
        }

        eventRepository.delete(event);
        }
    }

    private void checkOwnership(Event event, User user) {

        if (user.role == Role.ADMIN) {
            return;
        }

        if (user.role == Role.ORGANIZER
                && user.username.equals(
                    event.organizerUsername)) {

            return;
        }

        throw new ApiException(
            HttpStatus.FORBIDDEN,
            "You can only manage your own events"
        );
    }
}