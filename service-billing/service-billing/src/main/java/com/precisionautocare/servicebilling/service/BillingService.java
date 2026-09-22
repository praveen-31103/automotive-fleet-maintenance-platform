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

    public Billing createBill(Billing billing) {

        if (billingRepository.existsByBookingId(
                billing.getBookingId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bill already exists for booking ID: "
                            + billing.getBookingId()
            );
        }

        double subtotal =
                billing.getPartsCost()
                        + billing.getLabourCost();

        double gst = subtotal * 0.18;
        double total = subtotal + gst;

        billing.setGstAmount(gst);
        billing.setTotalAmount(total);

        if (billing.getPaymentStatus() == null) {
            billing.setPaymentStatus("PENDING");
        }

        if (billing.getInvoiceDate() == null) {
            billing.setInvoiceDate(
                    LocalDate.now()
            );
        }

        return billingRepository.save(billing);
    }

    public List<Billing> getAllBills() {
        return billingRepository.findAll();
    }

    public Billing getBillById(Long id) {

        return billingRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Bill not found"
                        )
                );
    }

    public Billing updateBill(
            Long id,
            Billing updatedBilling) {

        Billing existingBilling =
                getBillById(id);

        Long newBookingId =
                updatedBilling.getBookingId();

        /*
         * Prevent changing this bill to a booking
         * that already has another bill.
         *
         * Objects.equals() safely handles null
         * booking IDs.
         */
        if (newBookingId != null
                && !Objects.equals(
                existingBilling.getBookingId(),
                newBookingId)
                && billingRepository.existsByBookingId(
                newBookingId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another bill already exists for booking ID: "
                            + newBookingId
            );
        }

        existingBilling.setBookingId(
                updatedBilling.getBookingId()
        );

        existingBilling.setVehicleNumber(
                updatedBilling.getVehicleNumber()
        );

        existingBilling.setCustomerName(
                updatedBilling.getCustomerName()
        );

        existingBilling.setServiceType(
                updatedBilling.getServiceType()
        );

        existingBilling.setPartsCost(
                updatedBilling.getPartsCost()
        );

        existingBilling.setLabourCost(
                updatedBilling.getLabourCost()
        );

        existingBilling.setPaymentStatus(
                updatedBilling.getPaymentStatus()
        );

        double subtotal =
                updatedBilling.getPartsCost()
                        + updatedBilling.getLabourCost();

        double gst = subtotal * 0.18;
        double total = subtotal + gst;

        existingBilling.setGstAmount(gst);
        existingBilling.setTotalAmount(total);

        return billingRepository.save(existingBilling);
    }

    public void deleteBill(Long id) {

        Billing billing =
                getBillById(id);

        billingRepository.delete(billing);
    }
}