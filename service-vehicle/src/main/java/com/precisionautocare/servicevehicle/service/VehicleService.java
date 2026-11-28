
package com.precisionautocare.servicevehicle.service;

import com.precisionautocare.servicevehicle.entity.Vehicle;
import com.precisionautocare.servicevehicle.repository.VehicleRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;

    public VehicleService(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    // Get all vehicles for ADMIN, or only owned vehicles for CUSTOMER
    public List<Vehicle> getAllVehicles(String username, String role) {

        if ("ADMIN".equals(role)) {
            return vehicleRepository.findAll();
        }

        return vehicleRepository.findByOwnerUsername(username);
    }

    // Get a particular vehicle
    public Vehicle getVehicleById(
            Long id, String username, String role) {

        if ("ADMIN".equals(role)) {
            return vehicleRepository.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Vehicle not found"));
        }

        return vehicleRepository.findByIdAndOwnerUsername(id, username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Vehicle not found"));
    }

    // Add a new vehicle
    public Vehicle addVehicle(Vehicle vehicle, String username) {

        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "User not authenticated");
        }

        if (vehicleRepository.findByVehicleNumber(
                vehicle.getVehicleNumber()).isPresent()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Vehicle number already exists");
        }

        vehicle.setId(null);
        vehicle.setOwnerUsername(username);

        return vehicleRepository.save(vehicle);
    }

    // Update an existing vehicle
    public Vehicle updateVehicle(
            Long id, Vehicle updatedVehicle,
            String username, String role) {

        Vehicle existingVehicle =
                getVehicleById(id, username, role);

        if (updatedVehicle.getVehicleNumber() != null
                && !updatedVehicle.getVehicleNumber()
                .equals(existingVehicle.getVehicleNumber())) {

            if (vehicleRepository.findByVehicleNumber(
                    updatedVehicle.getVehicleNumber()).isPresent()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Vehicle number already exists");
            }

            existingVehicle.setVehicleNumber(
                    updatedVehicle.getVehicleNumber());
        }

        if (updatedVehicle.getBrand() != null) {
            existingVehicle.setBrand(updatedVehicle.getBrand());
        }

        if (updatedVehicle.getModel() != null) {
            existingVehicle.setModel(updatedVehicle.getModel());
        }

        if (updatedVehicle.getYear() != null) {
            existingVehicle.setYear(updatedVehicle.getYear());
        }

        if (updatedVehicle.getColor() != null) {
            existingVehicle.setColor(updatedVehicle.getColor());
        }

        return vehicleRepository.save(existingVehicle);
    }

    // Delete a vehicle
    public void deleteVehicle(
            Long id, String username, String role) {

        Vehicle vehicle = getVehicleById(id, username, role);

        vehicleRepository.delete(vehicle);
    }
}
