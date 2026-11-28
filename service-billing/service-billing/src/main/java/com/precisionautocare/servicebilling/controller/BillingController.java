
package com.precisionautocare.servicebilling.controller;

import com.precisionautocare.servicebilling.Billing;
import com.precisionautocare.servicebilling.service.BillingService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/billings")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @PostMapping
    public Billing createBill(@RequestBody Billing billing) {
        return billingService.createBill(billing);
    }

    @GetMapping
    public List<Billing> getAllBills() {
        return billingService.getAllBills();
    }

    @GetMapping("/{id}")
    public Billing getBillById(@PathVariable Long id) {
        return billingService.getBillById(id);
    }

    // ADMIN only: change an invoice's payment status
    @PatchMapping("/{id}/payment-status")
    public Billing updatePaymentStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request,
            @RequestHeader(value = "X-Authenticated-Role", required = false)
            String role) {

        if (role == null ||
                !(role.equalsIgnoreCase("ADMIN")
                        || role.equalsIgnoreCase("ROLE_ADMIN"))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only ADMIN can update payment status"
            );
        }

        return billingService.updatePaymentStatus(
                id,
                request.get("paymentStatus")
        );
    }

    @PutMapping("/{id}")
    public Billing updateBill(
            @PathVariable Long id,
            @RequestBody Billing billing) {

        return billingService.updateBill(id, billing);
    }

    @DeleteMapping("/{id}")
    public String deleteBill(@PathVariable Long id) {
        billingService.deleteBill(id);
        return "Bill deleted successfully";
    }
}
