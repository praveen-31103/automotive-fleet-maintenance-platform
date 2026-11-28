
package com.precisionautocare.apigateway.authorization;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(2)
public class RoleAuthorizationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        // Allow public authentication endpoints
        if (path.startsWith("/api/auth/")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Read role from the header provided by JwtAuthenticationFilter
        String role = request.getHeader("X-Authenticated-Role");

        if (role == null || role.isBlank()) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write("User role not found");
            return;
        }

        role = role.toUpperCase();

        if (role.equals("CUSTOMER")) {

            if (path.startsWith("/api/bookings")
                    || path.startsWith("/api/service-records")
                    || path.startsWith("/api/billings")
                    || path.startsWith("/api/vehicles")) {

                filterChain.doFilter(request, response);
                return;
            }

            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    "CUSTOMER does not have permission for this resource");
            return;
        }

        if (role.equals("TECHNICIAN")) {

            if (path.startsWith("/api/bookings")
                    || path.startsWith("/api/service-records")) {

                filterChain.doFilter(request, response);
                return;
            }

            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    "TECHNICIAN does not have permission for this resource");
            return;
        }

        if (role.equals("ADMIN")) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.getWriter().write("Invalid user role");
    }
}
