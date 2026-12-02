package com.example.ticketreservation.model;

import java.time.Instant;
import java.time.LocalDateTime;
import java.math.BigDecimal;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "events")
public class Event {

    @Id
    public String id;

    public String name;

    public String description;

    public String venue;

    public LocalDateTime eventDate;

    @Field(targetType = FieldType.DECIMAL128)
    public BigDecimal price;

    public int totalSeats;

    public int availableSeats;

    public String organizerUsername;

    public Instant createdAt = Instant.now();
}