package com.precisionautocare.servicebooking.repository;

import com.precisionautocare.servicebooking.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    boolean existsByServiceDateAndServiceTime(
            LocalDate serviceDate,
            LocalTime serviceTime
    );

    List<Booking> findByUsername(String username);
}