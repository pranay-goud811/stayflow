package com.stayflow.stayflow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "floors")
public class Floor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String floorName;

    private int totalFloorLights;
    private int workingFloorLights;
    private int totalCameras;
    private int workingCameras;

    @Column(nullable = false)
    private Long propertyId;

    public Floor() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFloorName() { return floorName; }
    public void setFloorName(String floorName) { this.floorName = floorName; }

    public int getTotalFloorLights() { return totalFloorLights; }
    public void setTotalFloorLights(int totalFloorLights) { this.totalFloorLights = totalFloorLights; }

    public int getWorkingFloorLights() { return workingFloorLights; }
    public void setWorkingFloorLights(int workingFloorLights) { this.workingFloorLights = workingFloorLights; }

    public int getTotalCameras() { return totalCameras; }
    public void setTotalCameras(int totalCameras) { this.totalCameras = totalCameras; }

    public int getWorkingCameras() { return workingCameras; }
    public void setWorkingCameras(int workingCameras) { this.workingCameras = workingCameras; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
}