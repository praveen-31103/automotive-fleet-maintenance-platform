package com.precisionautocare.servicebilling.controller;

import com.precisionautocare.servicebilling.Billing;
import com.precisionautocare.servicebilling.service.BillingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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