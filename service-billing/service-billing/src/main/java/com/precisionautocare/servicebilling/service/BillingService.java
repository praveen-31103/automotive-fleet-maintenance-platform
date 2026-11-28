
package com.precisionautocare.servicebilling.service;

import com.precisionautocare.servicebilling.Billing;
import com.precisionautocare.servicebilling.repository.BillingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
public class BillingService {

    private final BillingRepository billingRepository;

    public BillingService(BillingRepository billingRepository) {
        this.billingRepository = billingRepository;
    }

    // CREATE BILL
    public Billing createBill(Billing billing) {

        if (billing.getBookingId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking ID is required"
            );
        }

        if (billing.getCustomerName() == null
                || billing.getCustomerName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer name is required"
            );
        }

        if (billing.getVehicleNumber() == null
                || billing.getVehicleNumber().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vehicle number is required"
            );
        }

        if (billing.getServiceType() == null
                || billing.getServiceType().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Service type is required"
            );
        }

        if (!Double.isFinite(billing.getPartsCost())
                || !Double.isFinite(billing.getLabourCost())
                || billing.getPartsCost() < 0
                || billing.getLabourCost() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Costs must be valid, non-negative numbers"
            );
        }

        if (billingRepository.existsByBookingId(
                billing.getBookingId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bill already exists for booking ID: "
                            + billing.getBookingId()
            );
        }

        calculateTotals(billing);

        // New invoices are always created as PENDING
        billing.setPaymentStatus("PENDING");

        if (billing.getInvoiceDate() == null) {
            billing.setInvoiceDate(LocalDate.now());
        }

        return billingRepository.save(billing);
    }

    // GET ALL BILLS
    public List<Billing> getAllBills() {
        return billingRepository.findAll();
    }

    // GET BILL BY ID
    public Billing getBillById(Long id) {
        return billingRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Bill not found"
                        )
                );
    }

    // UPDATE ONLY PAYMENT STATUS
    public Billing updatePaymentStatus(Long id, String paymentStatus) {

        Billing existingBilling = getBillById(id);

        if (paymentStatus == null || paymentStatus.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment status is required"
            );
        }

        String status = paymentStatus.trim().toUpperCase();

        if (!status.equals("PAID") && !status.equals("PENDING")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment status must be PAID or PENDING"
            );
        }

        existingBilling.setPaymentStatus(status);

        return billingRepository.save(existingBilling);
    }

    // UPDATE COMPLETE BILL
    public Billing updateBill(Long id, Billing updatedBilling) {

        Billing existingBilling = getBillById(id);

        Long newBookingId = updatedBilling.getBookingId();

        if (newBookingId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Booking ID is required"
            );
        }

        if (!Objects.equals(
                existingBilling.getBookingId(),
                newBookingId)
                && billingRepository.existsByBookingId(newBookingId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another bill already exists for booking ID: "
                            + newBookingId
            );
        }

        if (updatedBilling.getCustomerName() == null
                || updatedBilling.getCustomerName().isBlank()
                || updatedBilling.getVehicleNumber() == null
                || updatedBilling.getVehicleNumber().isBlank()
                || updatedBilling.getServiceType() == null
                || updatedBilling.getServiceType().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer name, vehicle number and service type are required"
            );
        }

        if (!Double.isFinite(updatedBilling.getPartsCost())
                || !Double.isFinite(updatedBilling.getLabourCost())
                || updatedBilling.getPartsCost() < 0
                || updatedBilling.getLabourCost() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Costs must be valid, non-negative numbers"
            );
        }

        String status = updatedBilling.getPaymentStatus();

        if (status != null && !status.isBlank()) {
            status = status.trim().toUpperCase();

            if (!status.equals("PENDING")
                    && !status.equals("PAID")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Payment status must be PENDING or PAID"
                );
            }

            existingBilling.setPaymentStatus(status);
        }

        existingBilling.setBookingId(newBookingId);
        existingBilling.setVehicleNumber(
                updatedBilling.getVehicleNumber());
        existingBilling.setCustomerName(
                updatedBilling.getCustomerName());
        existingBilling.setServiceType(
                updatedBilling.getServiceType());
        existingBilling.setPartsCost(
                updatedBilling.getPartsCost());
        existingBilling.setLabourCost(
                updatedBilling.getLabourCost());

        calculateTotals(existingBilling);

        return billingRepository.save(existingBilling);
    }

    // CALCULATE GST AND TOTAL
    private void calculateTotals(Billing billing) {

        double subtotal =
                billing.getPartsCost() + billing.getLabourCost();

        double gst = Math.round(subtotal * 0.18 * 100.0) / 100.0;

        billing.setGstAmount(gst);
        billing.setTotalAmount(subtotal + gst);
    }

    // DELETE BILL
    public void deleteBill(Long id) {

        Billing billing = getBillById(id);

        billingRepository.delete(billing);
    }
}
