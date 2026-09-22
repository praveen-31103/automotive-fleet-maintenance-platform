package com.precisionautocare.servicerecord.service;

import com.precisionautocare.servicerecord.ServiceRecord;
import com.precisionautocare.servicerecord.client.BillingClient;
import com.precisionautocare.servicerecord.client.BookingClient;
import com.precisionautocare.servicerecord.client.BookingResponse;
import com.precisionautocare.servicerecord.client.BillingRequest;
import com.precisionautocare.servicerecord.repository.ServiceRecordRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ServiceRecordService {

    private final ServiceRecordRepository serviceRecordRepository;
    private final BookingClient bookingClient;
    private final BillingClient billingClient;

    public ServiceRecordService(
            ServiceRecordRepository serviceRecordRepository,
            BookingClient bookingClient,
            BillingClient billingClient) {

        this.serviceRecordRepository = serviceRecordRepository;
        this.bookingClient = bookingClient;
        this.billingClient = billingClient;
    }

    public ServiceRecord createRecord(
            ServiceRecord record,
            String username,
            String role) {

        BookingResponse booking;

        try {

            booking = bookingClient.getBookingById(
                    record.getBookingId(),
                    username,
                    role
            );

        } catch (Exception e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to fetch booking details"
            );
        }

        record.setVehicleNumber(
                booking.getVehicleNumber()
        );

        record.setServiceType(
                booking.getServiceType()
        );

        record.setServiceDate(
                booking.getServiceDate()
        );

        /*
         * Create billing before saving the service record.
         */

        try {

            BillingRequest billing =
                    new BillingRequest();

            billing.setBookingId(
                    record.getBookingId()
            );

            billing.setVehicleNumber(
                    record.getVehicleNumber()
            );

            billing.setServiceType(
                    record.getServiceType()
            );

            billing.setPartsCost(
                    record.getPartsCost()
            );

            billing.setLabourCost(
                    record.getLabourCost()
            );

            billingClient.createBill(billing);

        } catch (Exception e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to create billing record"
            );
        }

        ServiceRecord savedRecord =
                serviceRecordRepository.save(record);

        calculateHealthScore(savedRecord);

        return savedRecord;
    }

    public List<ServiceRecord> getAllRecords() {

        List<ServiceRecord> records =
                serviceRecordRepository.findAll();

        for (ServiceRecord record : records) {
            calculateHealthScore(record);
        }

        return records;
    }

    public ServiceRecord getRecordById(Long id) {

        ServiceRecord record =
                serviceRecordRepository.findById(id)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Service record not found"
                                )
                        );

        calculateHealthScore(record);

        return record;
    }

    public List<ServiceRecord> getRecordsByVehicle(
            String vehicleNumber) {

        List<ServiceRecord> records =
                serviceRecordRepository.findByVehicleNumber(
                        vehicleNumber
                );

        for (ServiceRecord record : records) {
            calculateHealthScore(record);
        }

        return records;
    }

    public ServiceRecord updateRecord(
            Long id,
            ServiceRecord updatedRecord) {

        ServiceRecord existingRecord =
                getRecordById(id);

        existingRecord.setTechnicianName(
                updatedRecord.getTechnicianName()
        );

        existingRecord.setServiceStatus(
                updatedRecord.getServiceStatus()
        );

        existingRecord.setRemarks(
                updatedRecord.getRemarks()
        );

        existingRecord.setPartsCost(
                updatedRecord.getPartsCost()
        );

        existingRecord.setLabourCost(
                updatedRecord.getLabourCost()
        );

        ServiceRecord savedRecord =
                serviceRecordRepository.save(
                        existingRecord
                );

        calculateHealthScore(savedRecord);

        return savedRecord;
    }

    public void deleteRecord(Long id) {

        ServiceRecord record =
                getRecordById(id);

        serviceRecordRepository.delete(record);
    }

    private void calculateHealthScore(
            ServiceRecord record) {

        List<ServiceRecord> records =
                serviceRecordRepository.findByVehicleNumber(
                        record.getVehicleNumber()
                );

        if (records.isEmpty()) {
            record.setMaintenanceHealthScore(100);
            record.setMaintenanceHealthStatus("HEALTHY");
            return;
        }

        LocalDate today =
                LocalDate.now();

        int score = 100;

        /*
         * Deduct 8 points for every service
         * performed during the last 365 days.
         * Maximum deduction = 40.
         */

        long recentServices =
                records.stream()
                        .filter(r ->
                                r.getServiceDate() != null
                                        && ChronoUnit.DAYS.between(
                                        r.getServiceDate(),
                                        today
                                ) <= 365
                        )
                        .count();

        int serviceDeduction =
                (int) Math.min(
                        recentServices * 8,
                        40
                );

        score -= serviceDeduction;

        /*
         * Deduct 15 points if the latest
         * service is older than 180 days.
         */

        LocalDate latestServiceDate =
                records.stream()
                        .map(ServiceRecord::getServiceDate)
                        .filter(date -> date != null)
                        .max(LocalDate::compareTo)
                        .orElse(null);

        if (latestServiceDate != null) {

            long daysSinceService =
                    ChronoUnit.DAYS.between(
                            latestServiceDate,
                            today
                    );

            if (daysSinceService > 180) {
                score -= 15;
            }
        }

        /*
         * Deduct 20 points if any service
         * is not completed.
         */

        boolean unresolvedService =
                records.stream()
                        .anyMatch(r ->
                                r.getServiceStatus() == null
                                        || !"COMPLETED".equalsIgnoreCase(
                                        r.getServiceStatus()
                                )
                        );

        if (unresolvedService) {
            score -= 20;
        }

        /*
         * Keep score between 0 and 100.
         */

        score = Math.max(
                0,
                Math.min(
                        score,
                        100
                )
        );

        record.setMaintenanceHealthScore(score);

        if (score >= 80) {

            record.setMaintenanceHealthStatus(
                    "HEALTHY"
            );

        } else if (score >= 60) {

            record.setMaintenanceHealthStatus(
                    "NEEDS_ATTENTION"
            );

        } else {

            record.setMaintenanceHealthStatus(
                    "CRITICAL"
            );
        }
    }
}