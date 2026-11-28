
package com.precisionautocare.servicevehicle.controller;

import com.precisionautocare.servicevehicle.entity.Vehicle;
import com.precisionautocare.servicevehicle.service.VehicleService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    // Get all vehicles
    @GetMapping
    public List<Vehicle> getAllVehicles(HttpServletRequest request) {

        String username = (String) request.getAttribute("username");
        String role = (String) request.getAttribute("role");

        return vehicleService.getAllVehicles(username, role);
    }

    // Get vehicle by ID
    @GetMapping("/{id}")
    public Vehicle getVehicleById(
            @PathVariable Long id,
            HttpServletRequest request) {

        String username = (String) request.getAttribute("username");
        String role = (String) request.getAttribute("role");

        return vehicleService.getVehicleById(id, username, role);
    }

    // Add a vehicle
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Vehicle addVehicle(
            @RequestBody Vehicle vehicle,
            HttpServletRequest request) {

        String username = (String) request.getAttribute("username");

        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not authenticated");
        }

        return vehicleService.addVehicle(vehicle, username);
    }

    // Update a vehicle
    @PutMapping("/{id}")
    public Vehicle updateVehicle(
            @PathVariable Long id,
            @RequestBody Vehicle vehicle,
            HttpServletRequest request) {

        String username = (String) request.getAttribute("username");
        String role = (String) request.getAttribute("role");

        return vehicleService.updateVehicle(
                id, vehicle, username, role);
    }

    // Delete a vehicle
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVehicle(
            @PathVariable Long id,
            HttpServletRequest request) {

        String username = (String) request.getAttribute("username");
        String role = (String) request.getAttribute("role");

        vehicleService.deleteVehicle(id, username, role);
    }
}
