
package com.precisionautocare.servicevehicle.repository;

import com.precisionautocare.servicevehicle.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    List<Vehicle> findByOwnerUsername(String ownerUsername);

    Optional<Vehicle> findByVehicleNumber(String vehicleNumber);

    Optional<Vehicle> findByIdAndOwnerUsername(Long id, String ownerUsername);

}
