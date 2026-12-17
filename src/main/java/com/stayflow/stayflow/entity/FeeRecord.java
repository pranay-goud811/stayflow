package com.stayflow.stayflow.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "fee_records")
public class FeeRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String billNumber;

    @Column(nullable = false)
    private Long hostelerId;

    private String hostelUniqueId;
    private String hostelerName;
    private String roomNumber;

    private int billingMonth; // 1 to 12
    private int billingYear;  // e.g., 2026
    private String monthLabel; // e.g., "December 2026"

    private double currentMonthFee;
    private double previousDue;
    private double totalPayable;
    private double paidAmount = 0.0;
    private double pendingAmount;

    // Status: PENDING, PARTIAL, PAID
    private String status = "PENDING";
    // Mode: NONE, UPI, CASH, CARD
    private String paymentMode = "NONE";

    private LocalDate dueDate;
    private LocalDate paidDate;

    @Column(nullable = false)
    private Long propertyId;

    private LocalDateTime createdAt = LocalDateTime.now();

    public FeeRecord() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBillNumber() { return billNumber; }
    public void setBillNumber(String billNumber) { this.billNumber = billNumber; }

    public Long getHostelerId() { return hostelerId; }
    public void setHostelerId(Long hostelerId) { this.hostelerId = hostelerId; }

    public String getHostelUniqueId() { return hostelUniqueId; }
    public void setHostelUniqueId(String hostelUniqueId) { this.hostelUniqueId = hostelUniqueId; }

    public String getHostelerName() { return hostelerName; }
    public void setHostelerName(String hostelerName) { this.hostelerName = hostelerName; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public int getBillingMonth() { return billingMonth; }
    public void setBillingMonth(int billingMonth) { this.billingMonth = billingMonth; }

    public int getBillingYear() { return billingYear; }
    public void setBillingYear(int billingYear) { this.billingYear = billingYear; }

    public String getMonthLabel() { return monthLabel; }
    public void setMonthLabel(String monthLabel) { this.monthLabel = monthLabel; }

    public double getCurrentMonthFee() { return currentMonthFee; }
    public void setCurrentMonthFee(double currentMonthFee) { this.currentMonthFee = currentMonthFee; }

    public double getPreviousDue() { return previousDue; }
    public void setPreviousDue(double previousDue) { this.previousDue = previousDue; }

    public double getTotalPayable() { return totalPayable; }
    public void setTotalPayable(double totalPayable) { this.totalPayable = totalPayable; }

    public double getPaidAmount() { return paidAmount; }
    public void setPaidAmount(double paidAmount) { this.paidAmount = paidAmount; }

    public double getPendingAmount() { return pendingAmount; }
    public void setPendingAmount(double pendingAmount) { this.pendingAmount = pendingAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public LocalDate getPaidDate() { return paidDate; }
    public void setPaidDate(LocalDate paidDate) { this.paidDate = paidDate; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}