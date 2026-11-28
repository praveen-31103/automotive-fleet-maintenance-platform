
package com.precisionautocare.servicerecord.repository;

import com.precisionautocare.servicerecord.ServiceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServiceRecordRepository
        extends JpaRepository<ServiceRecord, Long> {

    // Get all maintenance records for a vehicle
    List<ServiceRecord> findByVehicleNumber(String vehicleNumber);

    // Get all records assigned to a particular technician
    List<ServiceRecord> findByTechnicianUsername(String technicianUsername);

    // Get completed or other status records for a technician
    List<ServiceRecord> findByTechnicianUsernameAndServiceStatusIgnoreCase(
            String technicianUsername,
            String serviceStatus
    );

    // Get all records that have an assigned technician
    List<ServiceRecord> findByTechnicianUsernameIsNotNull();
}
