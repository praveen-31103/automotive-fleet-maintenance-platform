package com.precisionautocare.servicerecord.repository;

import com.precisionautocare.servicerecord.ServiceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceRecordRepository
        extends JpaRepository<ServiceRecord, Long> {

    List<ServiceRecord> findByVehicleNumber(
            String vehicleNumber
    );
}