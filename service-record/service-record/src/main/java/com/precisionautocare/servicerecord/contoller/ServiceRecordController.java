package com.precisionautocare.servicerecord.controller;

import com.precisionautocare.servicerecord.ServiceRecord;
import com.precisionautocare.servicerecord.service.ServiceRecordService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/service-records")
public class ServiceRecordController {

    private final ServiceRecordService serviceRecordService;

    public ServiceRecordController(
            ServiceRecordService serviceRecordService) {

        this.serviceRecordService =
                serviceRecordService;
    }

    @PostMapping
    public ServiceRecord createRecord(
            @RequestBody ServiceRecord record,
            @RequestHeader("X-Authenticated-Username")
            String username,
            @RequestHeader("X-Authenticated-Role")
            String role) {

        return serviceRecordService.createRecord(
                record,
                username,
                role
        );
    }

    @GetMapping
    public List<ServiceRecord> getAllRecords() {

        return serviceRecordService.getAllRecords();
    }

    @GetMapping("/{id}")
    public ServiceRecord getRecordById(
            @PathVariable Long id) {

        return serviceRecordService.getRecordById(id);
    }

    @GetMapping("/vehicle/{vehicleNumber}/health")
    public List<ServiceRecord> getVehicleHealth(
            @PathVariable String vehicleNumber) {

        return serviceRecordService
                .getRecordsByVehicle(vehicleNumber);
    }

    @PutMapping("/{id}")
    public ServiceRecord updateRecord(
            @PathVariable Long id,
            @RequestBody ServiceRecord record) {

        return serviceRecordService.updateRecord(
                id,
                record
        );
    }

    @DeleteMapping("/{id}")
    public String deleteRecord(
            @PathVariable Long id) {

        serviceRecordService.deleteRecord(id);

        return "Service record deleted successfully";
    }
}