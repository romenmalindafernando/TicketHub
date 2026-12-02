package com.example.ticketreservation.security;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import com.example.ticketreservation.model.User;
import com.example.ticketreservation.repository.UserRepository;

@Component
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository) {

        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String header =
            request.getHeader("Authorization");

        if (header != null
                && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext()
                    .getAuthentication() == null) {

            String token = header.substring(7);

            try {

                Claims claims =
                    jwtService.extractClaims(token);

                String username = claims.getSubject();
                String userId =
                    claims.get("userId", String.class);

                if (username != null
                        && userId != null
                        && claims.getExpiration() != null) {

                    User user = userRepository
                        .findByUsername(username)
                        .orElse(null);

                    if (user != null
                            && userId.equals(user.id)) {

                        var authorities = List.of(
                            new SimpleGrantedAuthority(
                                "ROLE_" + user.role.name()
                            )
                        );

                        var authentication =
                            new UsernamePasswordAuthenticationToken(
                                user.username,
                                null,
                                authorities
                            );

                        authentication.setDetails(
                            new WebAuthenticationDetailsSource()
                                .buildDetails(request)
                        );

                        SecurityContextHolder.getContext()
                            .setAuthentication(authentication);
                    }
                }

            } catch (JwtException | IllegalArgumentException ex) {

                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}