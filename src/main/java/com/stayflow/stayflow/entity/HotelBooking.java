package com.stayflow.stayflow.entity;

import com.stayflow.stayflow.service.AesEncryptorConverter;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "hotel_bookings")
public class HotelBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String bookingUniqueId;

    @Column(nullable = false)
    private Long roomId;

    private String roomNumber;
    private String roomType;

    @Column(nullable = false)
    private String guestName;

    @Column(nullable = false)
    private String guestEmail;

    @Column(nullable = false)
    @Convert(converter = AesEncryptorConverter.class)
    private String guestPhone;

    private int extraPersons = 0;
    private double extraPersonCost = 0.0;

    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private LocalDateTime actualCheckInTime;
    private LocalDateTime actualCheckOutTime;

    private double roomRentTotal = 0.0;
    private double foodOrdersTotal = 0.0;
    private double grandTotal = 0.0;
    private double paidAmount = 0.0;
    private double pendingAmount = 0.0;

    private String bookingStatus = "BOOKED";
    private String paymentStatus = "PENDING";
    private String paymentMode = "NONE";

    private String idProofName;
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    @Convert(converter = AesEncryptorConverter.class)
    private String idProofData;

    private boolean accountActivated = false;

    @Column(nullable = false)
    private Long propertyId;

    private LocalDateTime createdAt = LocalDateTime.now();

    public HotelBooking() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBookingUniqueId() { return bookingUniqueId; }
    public void setBookingUniqueId(String bookingUniqueId) { this.bookingUniqueId = bookingUniqueId; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }

    public String getGuestName() { return guestName; }
    public void setGuestName(String guestName) { this.guestName = guestName; }

    public String getGuestEmail() { return guestEmail; }
    public void setGuestEmail(String guestEmail) { this.guestEmail = guestEmail; }

    public String getGuestPhone() { return guestPhone; }
    public void setGuestPhone(String guestPhone) { this.guestPhone = guestPhone; }

    public int getExtraPersons() { return extraPersons; }
    public void setExtraPersons(int extraPersons) { this.extraPersons = extraPersons; }

    public double getExtraPersonCost() { return extraPersonCost; }
    public void setExtraPersonCost(double extraPersonCost) { this.extraPersonCost = extraPersonCost; }

    public LocalDate getCheckInDate() { return checkInDate; }
    public void setCheckInDate(LocalDate checkInDate) { this.checkInDate = checkInDate; }

    public LocalDate getCheckOutDate() { return checkOutDate; }
    public void setCheckOutDate(LocalDate checkOutDate) { this.checkOutDate = checkOutDate; }

    public LocalDateTime getActualCheckInTime() { return actualCheckInTime; }
    public void setActualCheckInTime(LocalDateTime actualCheckInTime) { this.actualCheckInTime = actualCheckInTime; }

    public LocalDateTime getActualCheckOutTime() { return actualCheckOutTime; }
    public void setActualCheckOutTime(LocalDateTime actualCheckOutTime) { this.actualCheckOutTime = actualCheckOutTime; }

    public double getRoomRentTotal() { return roomRentTotal; }
    public void setRoomRentTotal(double roomRentTotal) { this.roomRentTotal = roomRentTotal; }

    public double getFoodOrdersTotal() { return foodOrdersTotal; }
    public void setFoodOrdersTotal(double foodOrdersTotal) { this.foodOrdersTotal = foodOrdersTotal; }

    public double getGrandTotal() { return grandTotal; }
    public void setGrandTotal(double grandTotal) { this.grandTotal = grandTotal; }

    public double getPaidAmount() { return paidAmount; }
    public void setPaidAmount(double paidAmount) { this.paidAmount = paidAmount; }

    public double getPendingAmount() { return pendingAmount; }
    public void setPendingAmount(double pendingAmount) { this.pendingAmount = pendingAmount; }

    public String getBookingStatus() { return bookingStatus; }
    public void setBookingStatus(String bookingStatus) { this.bookingStatus = bookingStatus; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public String getIdProofName() { return idProofName; }
    public void setIdProofName(String idProofName) { this.idProofName = idProofName; }

    public String getIdProofData() { return idProofData; }
    public void setIdProofData(String idProofData) { this.idProofData = idProofData; }

    public boolean isAccountActivated() { return accountActivated; }
    public void setAccountActivated(boolean accountActivated) { this.accountActivated = accountActivated; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}