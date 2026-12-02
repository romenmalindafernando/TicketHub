package com.example.ticketreservation.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.example.ticketreservation.model.Event;

@Repository
public interface EventRepository
        extends MongoRepository<Event, String> {

    List<Event> findByOrganizerUsername(
        String organizerUsername
    );

    List<Event>
        findByNameContainingIgnoreCaseOrVenueContainingIgnoreCase(
            String name,
            String venue
        );

    boolean existsByOrganizerUsername(
        String organizerUsername
    );
}