package com.stayflow.stayflow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String roomNumber;

    private Long floorId;
    private String floorName;

    private String sharingType = "Triple Sharing"; // Single Sharing, Double Sharing, Triple Sharing
    private int bedCapacity;
    private int occupiedBeds = 0;
    private double monthlyFee;

    private int totalFans;
    private int workingFans;
    private int totalLights;
    private int workingLights;

    @Column(nullable = false)
    private Long propertyId;

    public Room() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public Long getFloorId() { return floorId; }
    public void setFloorId(Long floorId) { this.floorId = floorId; }

    public String getFloorName() { return floorName; }
    public void setFloorName(String floorName) { this.floorName = floorName; }

    public String getSharingType() { return sharingType; }
    public void setSharingType(String sharingType) { this.sharingType = sharingType; }

    public int getBedCapacity() { return bedCapacity; }
    public void setBedCapacity(int bedCapacity) { this.bedCapacity = bedCapacity; }

    public int getOccupiedBeds() { return occupiedBeds; }
    public void setOccupiedBeds(int occupiedBeds) { this.occupiedBeds = occupiedBeds; }

    public double getMonthlyFee() { return monthlyFee; }
    public void setMonthlyFee(double monthlyFee) { this.monthlyFee = monthlyFee; }

    public int getTotalFans() { return totalFans; }
    public void setTotalFans(int totalFans) { this.totalFans = totalFans; }

    public int getWorkingFans() { return workingFans; }
    public void setWorkingFans(int workingFans) { this.workingFans = workingFans; }

    public int getTotalLights() { return totalLights; }
    public void setTotalLights(int totalLights) { this.totalLights = totalLights; }

    public int getWorkingLights() { return workingLights; }
    public void setWorkingLights(int workingLights) { this.workingLights = workingLights; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
}