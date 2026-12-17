package com.stayflow.stayflow.entity;

import com.stayflow.stayflow.service.AesEncryptorConverter;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "coliving_maintenance_tickets")
public class MaintenanceTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ticketNumber;

    private Long residentId;
    private String residentName;
    private String roomNumber;

    private String category;
    private String priority = "MEDIUM";
    private String description;

    private String photoName;
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    @Convert(converter = AesEncryptorConverter.class)
    private String photoData;

    private String status = "OPEN";
    private String ownerRemark = "";

    @Column(nullable = false)
    private Long propertyId;

    private LocalDateTime createdAt = LocalDateTime.now();

    public MaintenanceTicket() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTicketNumber() { return ticketNumber; }
    public void setTicketNumber(String ticketNumber) { this.ticketNumber = ticketNumber; }

    public Long getResidentId() { return residentId; }
    public void setResidentId(Long residentId) { this.residentId = residentId; }

    public String getResidentName() { return residentName; }
    public void setResidentName(String residentName) { this.residentName = residentName; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getPhotoName() { return photoName; }
    public void setPhotoName(String photoName) { this.photoName = photoName; }

    public String getPhotoData() { return photoData; }
    public void setPhotoData(String photoData) { this.photoData = photoData; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOwnerRemark() { return ownerRemark; }
    public void setOwnerRemark(String ownerRemark) { this.ownerRemark = ownerRemark; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}