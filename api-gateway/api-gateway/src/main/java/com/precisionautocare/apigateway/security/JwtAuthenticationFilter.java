package com.precisionautocare.apigateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
@Order(1)
public class JwtAuthenticationFilter
        extends OncePerRequestFilter {

    private final String SECRET_KEY =
            System.getenv("JWT_SECRET");

    private SecretKey getSigningKey() {

        if (SECRET_KEY == null || SECRET_KEY.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET environment variable is not set"
            );
        }

        return Keys.hmacShaKeyFor(
                SECRET_KEY.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        if (path.startsWith("/api/auth/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String authorizationHeader =
                request.getHeader("Authorization");

        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {

            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED
            );

            response.getWriter().write(
                    "JWT token is required"
            );

            return;
        }

        String token =
                authorizationHeader.substring(7);

        try {

            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String username =
                    claims.getSubject();

            String role =
                    claims.get("role", String.class);

            request.setAttribute(
                    "username",
                    username
            );

            request.setAttribute(
                    "role",
                    role
            );

            System.out.println(
                    "Authenticated user: "
                            + username
                            + " | Role: "
                            + role
            );

            HttpServletRequest wrappedRequest =
                    new HttpServletRequestWrapper(request) {

                        @Override
                        public String getHeader(
                                String name) {

                            if ("X-Authenticated-Username"
                                    .equalsIgnoreCase(name)) {

                                return username;
                            }

                            if ("X-Authenticated-Role"
                                    .equalsIgnoreCase(name)) {

                                return role;
                            }

                            return super.getHeader(name);
                        }

                        @Override
                        public Enumeration<String> getHeaders(
                                String name) {

                            if ("X-Authenticated-Username"
                                    .equalsIgnoreCase(name)) {

                                return Collections.enumeration(
                                        List.of(username)
                                );
                            }

                            if ("X-Authenticated-Role"
                                    .equalsIgnoreCase(name)) {

                                return Collections.enumeration(
                                        List.of(role)
                                );
                            }

                            return super.getHeaders(name);
                        }

                        @Override
                        public Enumeration<String> getHeaderNames() {

                            Set<String> headers =
                                    new HashSet<>();

                            Enumeration<String>
                                    existingHeaders =
                                    super.getHeaderNames();

                            while (existingHeaders.hasMoreElements()) {

                                headers.add(
                                        existingHeaders.nextElement()
                                );
                            }

                            headers.add(
                                    "X-Authenticated-Username"
                            );

                            headers.add(
                                    "X-Authenticated-Role"
                            );

                            return Collections.enumeration(
                                    headers
                            );
                        }
                    };

            filterChain.doFilter(
                    wrappedRequest,
                    response
            );

        } catch (Exception e) {

            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED
            );

            response.getWriter().write(
                    "Invalid or expired JWT token"
            );
        }
    }
}