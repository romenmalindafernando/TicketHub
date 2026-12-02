package com.example.ticketreservation.model;

import java.time.Instant;
import java.math.BigDecimal;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document(collection = "reservations")
public class Reservation {

    @Id
    public String id;

    public String eventId;

    public String username;

    public int seats;

    @Field(targetType = FieldType.DECIMAL128)
    public BigDecimal unitPrice;

    @Field(targetType = FieldType.DECIMAL128)
    public BigDecimal totalPrice;

    public ReservationStatus status =
        ReservationStatus.CONFIRMED;

    public Instant createdAt = Instant.now();

    public Instant updatedAt = Instant.now();
}