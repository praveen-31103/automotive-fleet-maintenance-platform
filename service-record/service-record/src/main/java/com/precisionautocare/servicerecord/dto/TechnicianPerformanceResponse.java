
package com.precisionautocare.servicerecord.dto;

public class TechnicianPerformanceResponse {

    private String technicianUsername;
    private String technicianName;
    private long completedServices;
    private long distinctVehicles;

    public TechnicianPerformanceResponse() {
    }

    public TechnicianPerformanceResponse(
            String technicianUsername,
            String technicianName,
            long completedServices,
            long distinctVehicles) {

        this.technicianUsername = technicianUsername;
        this.technicianName = technicianName;
        this.completedServices = completedServices;
        this.distinctVehicles = distinctVehicles;
    }

    public String getTechnicianUsername() {
        return technicianUsername;
    }

    public void setTechnicianUsername(String technicianUsername) {
        this.technicianUsername = technicianUsername;
    }

    public String getTechnicianName() {
        return technicianName;
    }

    public void setTechnicianName(String technicianName) {
        this.technicianName = technicianName;
    }

    public long getCompletedServices() {
        return completedServices;
    }

    public void setCompletedServices(long completedServices) {
        this.completedServices = completedServices;
    }

    public long getDistinctVehicles() {
        return distinctVehicles;
    }

    public void setDistinctVehicles(long distinctVehicles) {
        this.distinctVehicles = distinctVehicles;
    }
}
