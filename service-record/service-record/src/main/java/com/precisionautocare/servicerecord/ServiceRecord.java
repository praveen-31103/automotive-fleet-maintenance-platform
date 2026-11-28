
package com.precisionautocare.servicerecord;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "service_records")
public class ServiceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long bookingId;
    private String vehicleNumber;
    private String serviceType;

    private String technicianName;

    // Login username of the technician who performed the service
    private String technicianUsername;

    private String serviceStatus;
    private String remarks;
    private LocalDate serviceDate;

    private double partsCost;
    private double labourCost;

    /*
     * Vehicle Maintenance Health Score
     * These fields are calculated by the service layer.
     */
    @Transient
    private Integer maintenanceHealthScore;

    @Transient
    private String maintenanceHealthStatus;

    public ServiceRecord() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public void setVehicleNumber(String vehicleNumber) {
        this.vehicleNumber = vehicleNumber;
    }

    public String getServiceType() {
        return serviceType;
    }

    public void setServiceType(String serviceType) {
        this.serviceType = serviceType;
    }

    public String getTechnicianName() {
        return technicianName;
    }

    public void setTechnicianName(String technicianName) {
        this.technicianName = technicianName;
    }

    public String getTechnicianUsername() {
        return technicianUsername;
    }

    public void setTechnicianUsername(String technicianUsername) {
        this.technicianUsername = technicianUsername;
    }

    public String getServiceStatus() {
        return serviceStatus;
    }

    public void setServiceStatus(String serviceStatus) {
        this.serviceStatus = serviceStatus;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public double getPartsCost() {
        return partsCost;
    }

    public void setPartsCost(double partsCost) {
        this.partsCost = partsCost;
    }

    public double getLabourCost() {
        return labourCost;
    }

    public void setLabourCost(double labourCost) {
        this.labourCost = labourCost;
    }

    public Integer getMaintenanceHealthScore() {
        return maintenanceHealthScore;
    }

    public void setMaintenanceHealthScore(
            Integer maintenanceHealthScore) {
        this.maintenanceHealthScore = maintenanceHealthScore;
    }

    public String getMaintenanceHealthStatus() {
        return maintenanceHealthStatus;
    }

    public void setMaintenanceHealthStatus(
            String maintenanceHealthStatus) {
        this.maintenanceHealthStatus = maintenanceHealthStatus;
    }
}
