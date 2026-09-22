package com.precisionautocare.servicerecord.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "service-booking")
public interface BookingClient {

    @GetMapping("/api/bookings/{id}")
    BookingResponse getBookingById(
            @PathVariable Long id,
            @RequestHeader("X-Authenticated-Username")
            String username,
            @RequestHeader("X-Authenticated-Role")
            String role
    );
}