package com.precisionautocare.servicerecord.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "service-billing")
public interface BillingClient {

    @PostMapping("/api/billings")
    Object createBill(@RequestBody BillingRequest billing);
}