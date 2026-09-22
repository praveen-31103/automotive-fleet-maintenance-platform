package com.precisionautocare.servicebooking.service;

import com.precisionautocare.servicebooking.entity.Booking;
import com.precisionautocare.servicebooking.repository.BookingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;

    public BookingService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public Booking createBooking(Booking booking) {

        boolean alreadyBooked =
                bookingRepository.existsByServiceDateAndServiceTime(
                        booking.getServiceDate(),
                        booking.getServiceTime()
                );

        if (alreadyBooked) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This service slot is already booked"
            );
        }

        booking.setStatus("CONFIRMED");

        return bookingRepository.save(booking);
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public List<Booking> getBookingsByUsername(String username) {
        return bookingRepository.findByUsername(username);
    }

    public Booking getBookingById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found"
                        )
                );
    }

    public Booking updateBooking(
            Long id,
            Booking updatedBooking) {

        Booking existingBooking =
                getBookingById(id);

        existingBooking.setUsername(
                updatedBooking.getUsername()
        );

        existingBooking.setCustomerName(
                updatedBooking.getCustomerName()
        );

        existingBooking.setVehicleNumber(
                updatedBooking.getVehicleNumber()
        );

        existingBooking.setServiceType(
                updatedBooking.getServiceType()
        );

        existingBooking.setServiceDate(
                updatedBooking.getServiceDate()
        );

        existingBooking.setServiceTime(
                updatedBooking.getServiceTime()
        );

        existingBooking.setStatus(
                updatedBooking.getStatus()
        );

        return bookingRepository.save(existingBooking);
    }

    public void deleteBooking(Long id) {
        Booking booking = getBookingById(id);
        bookingRepository.delete(booking);
    }
}