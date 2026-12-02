package com.example.ticketreservation.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.example.ticketreservation.model.User;
import com.example.ticketreservation.model.Role;

@Repository
public interface UserRepository
        extends MongoRepository<User, String> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    List<User> findByRole(Role role);

    long countByRole(Role role);
}