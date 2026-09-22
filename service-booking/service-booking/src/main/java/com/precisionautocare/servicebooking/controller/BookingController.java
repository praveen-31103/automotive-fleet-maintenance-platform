package com.precisionautocare.servicebooking.controller;

import com.precisionautocare.servicebooking.entity.Booking;
import com.precisionautocare.servicebooking.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public Booking createBooking(
            @RequestBody Booking booking,
            @RequestHeader("X-Authenticated-Username")
            String username) {

        booking.setUsername(username);

        return bookingService.createBooking(booking);
    }

    @GetMapping
    public List<Booking> getAllBookings(
            @RequestHeader("X-Authenticated-Username")
            String username,
            @RequestHeader("X-Authenticated-Role")
            String role) {

        if ("ADMIN".equals(role)) {
            return bookingService.getAllBookings();
        }

        return bookingService.getBookingsByUsername(username);
    }

    @GetMapping("/{id}")
    public Booking getBookingById(
            @PathVariable Long id,
            @RequestHeader("X-Authenticated-Username")
            String username,
            @RequestHeader("X-Authenticated-Role")
            String role) {

        Booking booking =
                bookingService.getBookingById(id);

        if ("ADMIN".equals(role)
                || username.equals(booking.getUsername())) {

            return booking;
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You do not have permission to access this booking"
        );
    }

    @PutMapping("/{id}")
    public Booking updateBooking(
            @PathVariable Long id,
            @RequestBody Booking booking,
            @RequestHeader("X-Authenticated-Username")
            String username,
            @RequestHeader("X-Authenticated-Role")
            String role) {

        Booking existingBooking =
                bookingService.getBookingById(id);

        if (!"ADMIN".equals(role)
                && !username.equals(existingBooking.getUsername())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to update this booking"
            );
        }

        if (!"ADMIN".equals(role)) {
            booking.setUsername(username);
        }

        return bookingService.updateBooking(id, booking);
    }

    @DeleteMapping("/{id}")
    public String deleteBooking(
            @PathVariable Long id,
            @RequestHeader("X-Authenticated-Username")
            String username,
            @RequestHeader("X-Authenticated-Role")
            String role) {

        Booking existingBooking =
                bookingService.getBookingById(id);

        if (!"ADMIN".equals(role)
                && !username.equals(existingBooking.getUsername())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to delete this booking"
            );
        }

        bookingService.deleteBooking(id);

        return "Booking deleted successfully";
    }
}