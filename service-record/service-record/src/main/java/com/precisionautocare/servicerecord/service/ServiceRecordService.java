
package com.precisionautocare.servicerecord.service;

import com.precisionautocare.servicerecord.ServiceRecord;
import com.precisionautocare.servicerecord.client.AuthClient;
import com.precisionautocare.servicerecord.client.AuthUserResponse;
import com.precisionautocare.servicerecord.client.BillingClient;
import com.precisionautocare.servicerecord.client.BillingRequest;
import com.precisionautocare.servicerecord.client.BookingClient;
import com.precisionautocare.servicerecord.client.BookingResponse;
import com.precisionautocare.servicerecord.dto.TechnicianPerformanceResponse;
import com.precisionautocare.servicerecord.repository.ServiceRecordRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ServiceRecordService {

    private final ServiceRecordRepository serviceRecordRepository;
    private final BookingClient bookingClient;
    private final BillingClient billingClient;
    private final AuthClient authClient;

    public ServiceRecordService(
            ServiceRecordRepository serviceRecordRepository,
            BookingClient bookingClient,
            BillingClient billingClient,
            AuthClient authClient) {

        this.serviceRecordRepository = serviceRecordRepository;
        this.bookingClient = bookingClient;
        this.billingClient = billingClient;
        this.authClient = authClient;
    }

    // ADMIN creates a maintenance record and assigns a technician.
    public ServiceRecord createRecord(
            ServiceRecord record,
            String username,
            String role) {

        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only ADMIN can create and assign maintenance records"
            );
        }

        if (record.getTechnicianUsername() == null
                || record.getTechnicianUsername().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please assign a technician"
            );
        }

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

        // Verify the selected account is actually a technician.
        AuthUserResponse technician;

        try {
            technician = authClient.getUserByUsername(
                    record.getTechnicianUsername(),
                    username,
                    role
            );
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to find the selected technician"
            );
        }

        if (technician == null
                || !"TECHNICIAN".equalsIgnoreCase(technician.getRole())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected account is not a technician"
            );
        }

        // Always use verified account details.
        record.setTechnicianUsername(technician.getUsername());

        record.setTechnicianName(
                technician.getFullName() == null
                        || technician.getFullName().isBlank()
                        ? technician.getUsername()
                        : technician.getFullName()
        );

        record.setVehicleNumber(booking.getVehicleNumber());
        record.setServiceType(booking.getServiceType());
        record.setServiceDate(booking.getServiceDate());

        // Create billing before saving the service record.
        try {
            BillingRequest billing = new BillingRequest();

            billing.setBookingId(record.getBookingId());
            billing.setVehicleNumber(record.getVehicleNumber());
            billing.setServiceType(record.getServiceType());
            billing.setPartsCost(record.getPartsCost());
            billing.setLabourCost(record.getLabourCost());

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

    // Return records according to the logged-in user's role.
    public List<ServiceRecord> getAllRecords(
            String username,
            String role) {

        List<ServiceRecord> records =
                serviceRecordRepository.findAll();

        if ("ADMIN".equalsIgnoreCase(role)) {
            return calculateScores(records);
        }

        if ("TECHNICIAN".equalsIgnoreCase(role)) {

            records = serviceRecordRepository
                    .findByTechnicianUsername(username);

            return calculateScores(records);
        }

        if ("CUSTOMER".equalsIgnoreCase(role)) {

            records = records.stream()
                    .filter(record ->
                            canAccessRecord(record, username, role))
                    .toList();

            return calculateScores(records);
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied"
        );
    }

    // TECHNICIAN performance: own completed services and distinct vehicles.
    public TechnicianPerformanceResponse getTechnicianPerformance(
            String username,
            String role) {

        if (!"TECHNICIAN".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only technicians can access their own performance"
            );
        }

        List<ServiceRecord> records =
                serviceRecordRepository.findByTechnicianUsername(username);

        return buildTechnicianPerformance(username, records);
    }

    // ADMIN performance: technician-wise statistics.
    public List<TechnicianPerformanceResponse> getAllTechnicianPerformance(
            String username,
            String role) {

        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only ADMIN can view all technician performance"
            );
        }

        List<ServiceRecord> records =
                serviceRecordRepository.findByTechnicianUsernameIsNotNull();

        Map<String, List<ServiceRecord>> groupedRecords =
                new LinkedHashMap<>();

        for (ServiceRecord record : records) {

            String technicianUsername =
                    record.getTechnicianUsername();

            groupedRecords
                    .computeIfAbsent(
                            technicianUsername,
                            key -> new ArrayList<>()
                    )
                    .add(record);
        }

        List<TechnicianPerformanceResponse> performanceList =
                new ArrayList<>();

        for (Map.Entry<String, List<ServiceRecord>> entry
                : groupedRecords.entrySet()) {

            performanceList.add(
                    buildTechnicianPerformance(
                            entry.getKey(),
                            entry.getValue()
                    )
            );
        }

        return performanceList;
    }

    // Calculate performance from actual maintenance records.
    private TechnicianPerformanceResponse buildTechnicianPerformance(
            String technicianUsername,
            List<ServiceRecord> records) {

        long completedServices = records.stream()
                .filter(record ->
                        "COMPLETED".equalsIgnoreCase(
                                record.getServiceStatus()
                        )
                )
                .count();

        long distinctVehicles = records.stream()
                .map(ServiceRecord::getVehicleNumber)
                .filter(vehicleNumber ->
                        vehicleNumber != null
                                && !vehicleNumber.isBlank()
                )
                .distinct()
                .count();

        String technicianName = records.stream()
                .map(ServiceRecord::getTechnicianName)
                .filter(name ->
                        name != null && !name.isBlank()
                )
                .findFirst()
                .orElse(technicianUsername);

        return new TechnicianPerformanceResponse(
                technicianUsername,
                technicianName,
                completedServices,
                distinctVehicles
        );
    }

    public ServiceRecord getRecordById(
            Long id,
            String username,
            String role) {

        ServiceRecord record =
                serviceRecordRepository.findById(id)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Service record not found"
                                )
                        );

        checkRecordAccess(record, username, role);

        calculateHealthScore(record);

        return record;
    }

    public List<ServiceRecord> getRecordsByVehicle(
            String vehicleNumber,
            String username,
            String role) {

        List<ServiceRecord> records =
                serviceRecordRepository.findByVehicleNumber(
                        vehicleNumber
                );

        records = records.stream()
                .filter(record ->
                        canAccessRecord(record, username, role))
                .toList();

        return calculateScores(records);
    }

    // Technician can update only their own assigned service.
    // ADMIN can update records and reassign technicians.
    public ServiceRecord updateRecord(
            Long id,
            ServiceRecord updatedRecord,
            String username,
            String role) {

        ServiceRecord existingRecord =
                getRecordById(id, username, role);

        if (!"ADMIN".equalsIgnoreCase(role)
                && !"TECHNICIAN".equalsIgnoreCase(role)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot update maintenance records"
            );
        }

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

        // Only ADMIN can change the assigned technician.
        if ("ADMIN".equalsIgnoreCase(role)
                && updatedRecord.getTechnicianUsername() != null
                && !updatedRecord.getTechnicianUsername().isBlank()) {

            AuthUserResponse technician;

            try {
                technician = authClient.getUserByUsername(
                        updatedRecord.getTechnicianUsername(),
                        username,
                        role
                );
            } catch (Exception e) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unable to find the selected technician"
                );
            }

            if (technician == null
                    || !"TECHNICIAN".equalsIgnoreCase(technician.getRole())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected account is not a technician"
                );
            }

            existingRecord.setTechnicianUsername(
                    technician.getUsername()
            );

            existingRecord.setTechnicianName(
                    technician.getFullName() == null
                            || technician.getFullName().isBlank()
                            ? technician.getUsername()
                            : technician.getFullName()
            );
        }

        ServiceRecord savedRecord =
                serviceRecordRepository.save(existingRecord);

        calculateHealthScore(savedRecord);

        return savedRecord;
    }

    // Only ADMIN can delete maintenance records.
    public void deleteRecord(
            Long id,
            String username,
            String role) {

        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only ADMIN can delete maintenance records"
            );
        }

        ServiceRecord record =
                getRecordById(id, username, role);

        serviceRecordRepository.delete(record);
    }

    private boolean canAccessRecord(
            ServiceRecord record,
            String username,
            String role) {

        if ("ADMIN".equalsIgnoreCase(role)) {
            return true;
        }

        if ("TECHNICIAN".equalsIgnoreCase(role)) {
            return username.equals(record.getTechnicianUsername());
        }

        if ("CUSTOMER".equalsIgnoreCase(role)) {
            try {
                bookingClient.getBookingById(
                        record.getBookingId(),
                        username,
                        role
                );

                return true;

            } catch (Exception e) {
                return false;
            }
        }

        return false;
    }

    private void checkRecordAccess(
            ServiceRecord record,
            String username,
            String role) {

        if (!canAccessRecord(record, username, role)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to access this service record"
            );
        }
    }

    private List<ServiceRecord> calculateScores(
            List<ServiceRecord> records) {

        for (ServiceRecord record : records) {
            calculateHealthScore(record);
        }

        return records;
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

        LocalDate today = LocalDate.now();

        int score = 100;

        // Deduct 8 points for each service in the last 365 days.
        long recentServices = records.stream()
                .filter(r ->
                        r.getServiceDate() != null
                                && ChronoUnit.DAYS.between(
                                r.getServiceDate(),
                                today
                        ) >= 0
                                && ChronoUnit.DAYS.between(
                                r.getServiceDate(),
                                today
                        ) <= 365
                )
                .count();

        int serviceDeduction = (int) Math.min(
                recentServices * 8,
                40
        );

        score -= serviceDeduction;

        // Deduct 15 points if latest service is older than 180 days.
        LocalDate latestServiceDate = records.stream()
                .map(ServiceRecord::getServiceDate)
                .filter(date -> date != null)
                .max(LocalDate::compareTo)
                .orElse(null);

        if (latestServiceDate != null) {

            long daysSinceService = ChronoUnit.DAYS.between(
                    latestServiceDate,
                    today
            );

            if (daysSinceService > 180) {
                score -= 15;
            }
        }

        // Deduct 20 points if any service is unresolved.
        boolean unresolvedService = records.stream()
                .anyMatch(r ->
                        r.getServiceStatus() == null
                                || !"COMPLETED".equalsIgnoreCase(
                                r.getServiceStatus()
                        )
                );

        if (unresolvedService) {
            score -= 20;
        }

        score = Math.max(0, Math.min(score, 100));

        record.setMaintenanceHealthScore(score);

        if (score >= 80) {
            record.setMaintenanceHealthStatus("HEALTHY");
        } else if (score >= 60) {
            record.setMaintenanceHealthStatus("NEEDS_ATTENTION");
        } else {
            record.setMaintenanceHealthStatus("CRITICAL");
        }
    }
}
