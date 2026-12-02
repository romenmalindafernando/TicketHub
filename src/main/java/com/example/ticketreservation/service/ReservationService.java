package com.example.ticketreservation.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.ticketreservation.config.BookingLock;
import com.example.ticketreservation.dto.ReservationRequest;
import com.example.ticketreservation.dto.ReservationUpdateRequest;
import com.example.ticketreservation.exception.ApiException;
import com.example.ticketreservation.model.*;
import com.example.ticketreservation.repository.*;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;

    private final EventRepository eventRepository;

    private final AuthService authService;

    private final MongoTemplate mongoTemplate;

    public ReservationService(
            ReservationRepository reservationRepository,
            EventRepository eventRepository,
            AuthService authService,
            MongoTemplate mongoTemplate) {

        this.reservationRepository = reservationRepository;
        this.eventRepository = eventRepository;
        this.authService = authService;
        this.mongoTemplate = mongoTemplate;
    }

    public Reservation create(
            ReservationRequest request,
            String username) {

        synchronized (BookingLock.LOCK) {

            User user = authService.getCurrentUser(username);

            if (user.role != Role.CUSTOMER) {

                throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Only customers can book tickets"
                );
            }

            validateSeats(request.seats());

            Event event = getEvent(request.eventId());

            takeSeats(event.id, request.seats());

            try {

                Reservation reservation = new Reservation();

                reservation.eventId = event.id;
                reservation.username = username;
                reservation.seats = request.seats();
                reservation.unitPrice = event.price;

                reservation.totalPrice =
                    event.price.multiply(
                        BigDecimal.valueOf(request.seats())
                    );

                reservation.status =
                    ReservationStatus.CONFIRMED;

                return reservationRepository.save(reservation);

            } catch (RuntimeException ex) {

                releaseSeats(event.id, request.seats());

                throw ex;
            }
        }
    }

    public List<Reservation> findMyReservations(
            String username) {

        User user = authService.getCurrentUser(username);

        if (user.role != Role.CUSTOMER) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Only customers can access this endpoint"
            );
        }

        return reservationRepository.findByUsername(username);
    }

    public List<Reservation> findAll(String username) {

        User user = authService.getCurrentUser(username);

        if (user.role == Role.ADMIN) {

            return reservationRepository.findAll();
        }

        if (user.role == Role.ORGANIZER) {

            List<String> eventIds = eventRepository
                .findByOrganizerUsername(username)
                .stream()
                .map(event -> event.id)
                .toList();

            if (eventIds.isEmpty()) {
                return List.of();
            }

            return reservationRepository
                .findByEventIdIn(eventIds);
        }

        throw new ApiException(
            HttpStatus.FORBIDDEN,
            "Only staff can view event reservations"
        );
    }

    public Reservation update(
            String id,
            ReservationUpdateRequest request,
            String username) {

        synchronized (BookingLock.LOCK) {

            Reservation reservation = getReservation(id);

            User user = authService.getCurrentUser(username);

            checkOwnership(reservation, user);

            checkConfirmed(reservation);

            validateSeats(request.seats());

            int difference =
                request.seats() - reservation.seats;

            if (difference == 0) {
                return reservation;
            }

            if (difference > 0) {

                takeSeats(reservation.eventId, difference);

            } else {

                releaseSeats(
                    reservation.eventId,
                    -difference
                );
            }

            try {

                reservation.seats = request.seats();

                reservation.totalPrice =
                    reservation.unitPrice.multiply(
                        BigDecimal.valueOf(request.seats())
                    );

                reservation.updatedAt = Instant.now();

                return reservationRepository.save(reservation);

            } catch (RuntimeException ex) {

                if (difference > 0) {

                    releaseSeats(
                        reservation.eventId,
                        difference
                    );

                } else {

                    takeSeats(
                        reservation.eventId,
                        -difference
                    );
                }

                throw ex;
            }
        }
    }

    public void cancel(
            String id,
            String username) {

        synchronized (BookingLock.LOCK) {

            Reservation reservation = getReservation(id);

            User user = authService.getCurrentUser(username);

            checkOwnership(reservation, user);

            checkConfirmed(reservation);

            releaseSeats(
                reservation.eventId,
                reservation.seats
            );

            try {

                reservation.status =
                    ReservationStatus.CANCELLED;

                reservation.updatedAt = Instant.now();

                reservationRepository.save(reservation);

            } catch (RuntimeException ex) {

                takeSeats(
                    reservation.eventId,
                    reservation.seats
                );

                throw ex;
            }
        }
    }

    private Event getEvent(String eventId) {

        return eventRepository.findById(eventId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "Event not found"
            ));
    }

    private Reservation getReservation(String id) {

        return reservationRepository.findById(id)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "Reservation not found"
            ));
    }

    private void takeSeats(String eventId, int seats) {

        Query query = new Query(
            Criteria.where("_id").is(eventId)
                .and("availableSeats").gte(seats)
        );

        Update update = new Update()
            .inc("availableSeats", -seats);

        Event result = mongoTemplate.findAndModify(
            query,
            update,
            FindAndModifyOptions.options().returnNew(true),
            Event.class
        );

        if (result == null) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "Not enough available seats"
            );
        }
    }

    private void releaseSeats(String eventId, int seats) {

        Query query = new Query(
            Criteria.where("_id").is(eventId)
        );

        Update update = new Update()
            .inc("availableSeats", seats);

        Event result = mongoTemplate.findAndModify(
            query,
            update,
            FindAndModifyOptions.options().returnNew(true),
            Event.class
        );

        if (result == null) {

            throw new ApiException(
                HttpStatus.NOT_FOUND,
                "Event not found"
            );
        }
    }

    private void validateSeats(int seats) {

        if (seats < 1 || seats > 10) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Reservation must contain 1 to 10 seats"
            );
        }
    }

    private void checkOwnership(
            Reservation reservation,
            User user) {

        if (user.role == Role.ADMIN) {
            return;
        }

        if (user.role == Role.CUSTOMER
                && user.username.equals(
                    reservation.username)) {

            return;
        }

        throw new ApiException(
            HttpStatus.FORBIDDEN,
            "You can only manage your own reservations"
        );
    }

    private void checkConfirmed(
            Reservation reservation) {

        if (reservation.status
                != ReservationStatus.CONFIRMED) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "Reservation has already been cancelled"
            );
        }
    }
}