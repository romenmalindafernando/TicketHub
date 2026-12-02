package com.example.ticketreservation.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Document(collection = "users")
public class User {

    @Id
    public String id;

    @Indexed(unique = true)
    public String username;

    @JsonIgnore
    public String password;

    public String fullName;

    public Role role = Role.CUSTOMER;

    public Instant createdAt = Instant.now();
}