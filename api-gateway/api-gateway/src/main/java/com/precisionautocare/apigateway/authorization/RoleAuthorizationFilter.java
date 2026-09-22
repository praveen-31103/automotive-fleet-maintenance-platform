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

        // Authentication endpoints are public
        if (path.startsWith("/api/auth/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String role = (String) request.getAttribute("role");

        // If JWT filter did not provide a role
        if (role == null) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write("User role not found");
            return;
        }

        /*
         * CUSTOMER permissions
         */
        if (role.equals("CUSTOMER")) {

            if (path.startsWith("/api/bookings")
                    || path.startsWith("/api/service-records")
                    || path.startsWith("/api/billings")) {

                filterChain.doFilter(request, response);
                return;
            }

            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    "CUSTOMER does not have permission for this resource"
            );
            return;
        }

        /*
         * TECHNICIAN permissions
         */
        if (role.equals("TECHNICIAN")) {

            if (path.startsWith("/api/bookings")
                    || path.startsWith("/api/service-records")) {

                filterChain.doFilter(request, response);
                return;
            }

            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                    "TECHNICIAN does not have permission for this resource"
            );
            return;
        }

        /*
         * ADMIN has full access
         */
        if (role.equals("ADMIN")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Unknown role
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.getWriter().write("Invalid user role");
    }
}