package com.precisionautocare.servicebilling.repository;

import com.precisionautocare.servicebilling.Billing;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingRepository extends JpaRepository<Billing, Long> {

    boolean existsByBookingId(Long bookingId);
}