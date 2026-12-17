package com.stayflow.stayflow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "hotel_rooms")
public class HotelRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String roomNumber;

    private String floorName;
    private String roomType = "Deluxe"; // Single, Deluxe, Suite, Family Room
    private int maxGuests = 2;

    // Dynamic Pricing: Weekday vs Weekend (Fri/Sat/Sun)
    private double weekdayPrice;
    private double weekendPrice;
    private double extraPersonCharge = 500.0;

    private String amenities; // e.g., AC, Wi-Fi, Smart TV, Balcony

    private String photoName;
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String photoData;

    // Live Housekeeping Color Status: CLEAN (Green), OCCUPIED (Red), DIRTY (Yellow)
    private String housekeepingStatus = "CLEAN";

    @Column(nullable = false)
    private Long propertyId;

    public HotelRoom() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public String getFloorName() { return floorName; }
    public void setFloorName(String floorName) { this.floorName = floorName; }

    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }

    public int getMaxGuests() { return maxGuests; }
    public void setMaxGuests(int maxGuests) { this.maxGuests = maxGuests; }

    public double getWeekdayPrice() { return weekdayPrice; }
    public void setWeekdayPrice(double weekdayPrice) { this.weekdayPrice = weekdayPrice; }

    public double getWeekendPrice() { return weekendPrice; }
    public void setWeekendPrice(double weekendPrice) { this.weekendPrice = weekendPrice; }

    public double getExtraPersonCharge() { return extraPersonCharge; }
    public void setExtraPersonCharge(double extraPersonCharge) { this.extraPersonCharge = extraPersonCharge; }

    public String getAmenities() { return amenities; }
    public void setAmenities(String amenities) { this.amenities = amenities; }

    public String getPhotoName() { return photoName; }
    public void setPhotoName(String photoName) { this.photoName = photoName; }

    public String getPhotoData() { return photoData; }
    public void setPhotoData(String photoData) { this.photoData = photoData; }

    public String getHousekeepingStatus() { return housekeepingStatus; }
    public void setHousekeepingStatus(String housekeepingStatus) { this.housekeepingStatus = housekeepingStatus; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
}