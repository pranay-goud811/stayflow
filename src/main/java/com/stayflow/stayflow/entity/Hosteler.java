package com.stayflow.stayflow.entity;

import com.stayflow.stayflow.service.AesEncryptorConverter;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "hostelers")
public class Hosteler {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String hostelUniqueId;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    @Convert(converter = AesEncryptorConverter.class)
    private String phone;

    private Long roomId;
    private String roomNumber;
    private double monthlyFee;

    private LocalDate joinDate;
    private LocalDate leaveDate;
    private String status = "ACTIVE";

    private String parentName;

    @Convert(converter = AesEncryptorConverter.class)
    private String parentPhone;

    private String parentEmail;
    private String guardianName;

    @Convert(converter = AesEncryptorConverter.class)
    private String guardianPhone;

    private String studentIdProofName;
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    @Convert(converter = AesEncryptorConverter.class)
    private String studentIdProofData;

    private String parentIdProofName;
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    @Convert(converter = AesEncryptorConverter.class)
    private String parentIdProofData;

    private boolean accountActivated = false;

    @Column(nullable = false)
    private Long propertyId;

    public Hosteler() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getHostelUniqueId() { return hostelUniqueId; }
    public void setHostelUniqueId(String hostelUniqueId) { this.hostelUniqueId = hostelUniqueId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public double getMonthlyFee() { return monthlyFee; }
    public void setMonthlyFee(double monthlyFee) { this.monthlyFee = monthlyFee; }

    public LocalDate getJoinDate() { return joinDate; }
    public void setJoinDate(LocalDate joinDate) { this.joinDate = joinDate; }

    public LocalDate getLeaveDate() { return leaveDate; }
    public void setLeaveDate(LocalDate leaveDate) { this.leaveDate = leaveDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getParentName() { return parentName; }
    public void setParentName(String parentName) { this.parentName = parentName; }

    public String getParentPhone() { return parentPhone; }
    public void setParentPhone(String parentPhone) { this.parentPhone = parentPhone; }

    public String getParentEmail() { return parentEmail; }
    public void setParentEmail(String parentEmail) { this.parentEmail = parentEmail; }

    public String getGuardianName() { return guardianName; }
    public void setGuardianName(String guardianName) { this.guardianName = guardianName; }

    public String getGuardianPhone() { return guardianPhone; }
    public void setGuardianPhone(String guardianPhone) { this.guardianPhone = guardianPhone; }

    public String getStudentIdProofName() { return studentIdProofName; }
    public void setStudentIdProofName(String studentIdProofName) { this.studentIdProofName = studentIdProofName; }

    public String getStudentIdProofData() { return studentIdProofData; }
    public void setStudentIdProofData(String studentIdProofData) { this.studentIdProofData = studentIdProofData; }

    public String getParentIdProofName() { return parentIdProofName; }
    public void setParentIdProofName(String parentIdProofName) { this.parentIdProofName = parentIdProofName; }

    public String getParentIdProofData() { return parentIdProofData; }
    public void setParentIdProofData(String parentIdProofData) { this.parentIdProofData = parentIdProofData; }

    public boolean isAccountActivated() { return accountActivated; }
    public void setAccountActivated(boolean accountActivated) { this.accountActivated = accountActivated; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
}