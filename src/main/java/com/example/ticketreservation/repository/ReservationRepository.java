package com.example.ticketreservation.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.example.ticketreservation.model.Reservation;
import com.example.ticketreservation.model.ReservationStatus;

@Repository
public interface ReservationRepository
        extends MongoRepository<Reservation, String> {

    List<Reservation> findByUsername(String username);

    List<Reservation> findByEventId(String eventId);

    List<Reservation> findByEventIdIn(List<String> eventIds);

    List<Reservation> findByStatus(
        ReservationStatus status
    );

    boolean existsByUsernameAndStatus(
        String username,
        ReservationStatus status
    );

    boolean existsByEventId(String eventId);

    boolean existsByEventIdAndStatus(
        String eventId,
        ReservationStatus status
    );

    long countByStatus(ReservationStatus status);
}