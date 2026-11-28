
package com.precisionautocare.servicerecord.controller;

import com.precisionautocare.servicerecord.ServiceRecord;
import com.precisionautocare.servicerecord.dto.TechnicianPerformanceResponse;
import com.precisionautocare.servicerecord.service.ServiceRecordService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/service-records")
public class ServiceRecordController {

    private final ServiceRecordService serviceRecordService;

    public ServiceRecordController(
            ServiceRecordService serviceRecordService) {
        this.serviceRecordService = serviceRecordService;
    }

    @PostMapping
    public ServiceRecord createRecord(
            @RequestBody ServiceRecord record,
            @RequestHeader("X-Authenticated-Username") String username,
            @RequestHeader("X-Authenticated-Role") String role) {

        return serviceRecordService.createRecord(record, username, role);
    }

    @GetMapping
    public List<ServiceRecord> getAllRecords(
            @RequestHeader("X-Authenticated-Username") String username,
            @RequestHeader("X-Authenticated-Role") String role) {

        return serviceRecordService.getAllRecords(username, role);
    }

    @GetMapping("/{id}")
    public ServiceRecord getRecordById(
            @PathVariable Long id,
            @RequestHeader("X-Authenticated-Username") String username,
            @RequestHeader("X-Authenticated-Role") String role) {

        return serviceRecordService.getRecordById(id, username, role);
    }

    @GetMapping("/vehicle/{vehicleNumber}/health")
    public List<ServiceRecord> getRecordsByVehicle(
            @PathVariable String vehicleNumber,
            @RequestHeader("X-Authenticated-Username") String username,
            @RequestHeader("X-Authenticated-Role") String role) {

        return serviceRecordService.getRecordsByVehicle(
                vehicleNumber, username, role);
    }

    // Technician's own performance
    @GetMapping("/performance/me")
    public TechnicianPerformanceResponse getMyPerformance(
            @RequestHeader("X-Authenticated-Username") String username,
            @RequestHeader("X-Authenticated-Role") String role) {

        return serviceRecordService.getTechnicianPerformance(
                username, role);
    }

    // All technicians' performance for ADMIN
    @GetMapping("/performance/technicians")
    public List<TechnicianPerformanceResponse> getAllTechnicianPerformance(
            @RequestHeader("X-Authenticated-Username") String username,
            @RequestHeader("X-Authenticated-Role") String role) {

        return serviceRecordService.getAllTechnicianPerformance(
                username, role);
    }

    @PutMapping("/{id}")
    public ServiceRecord updateRecord(
            @PathVariable Long id,
            @RequestBody ServiceRecord record,
            @RequestHeader("X-Authenticated-Username") String username,
            @RequestHeader("X-Authenticated-Role") String role) {

        return serviceRecordService.updateRecord(
                id, record, username, role);
    }

    @DeleteMapping("/{id}")
    public String deleteRecord(
            @PathVariable Long id,
            @RequestHeader("X-Authenticated-Username") String username,
            @RequestHeader("X-Authenticated-Role") String role) {

        serviceRecordService.deleteRecord(id, username, role);
        return "Service record deleted successfully";
    }
}
