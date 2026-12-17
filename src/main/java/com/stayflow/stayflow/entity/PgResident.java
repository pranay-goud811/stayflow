package com.stayflow.stayflow.entity;

import com.stayflow.stayflow.service.AesEncryptorConverter;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "pg_residents")
public class PgResident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String pgUniqueId;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    @Convert(converter = AesEncryptorConverter.class)
    private String phone;

    private String companyName;
    private String workShift = "DAY_SHIFT";

    private Long roomId;
    private String roomNumber;
    private String sharingType;

    private String rentCycle = "MONTHLY";
    private boolean withFood = true;
    private double baseRent;
    private double foodFee = 0.0;
    private double totalCycleFee;

    private double securityDeposit = 0.0;
    private double advancePaid = 0.0;

    private LocalDate joinDate;
    private LocalDate leaveDate;
    private String status = "ACTIVE";

    private String emergencyContactName;

    @Convert(converter = AesEncryptorConverter.class)
    private String emergencyContactPhone;

    private String idProofName;
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    @Convert(converter = AesEncryptorConverter.class)
    private String idProofData;

    private boolean accountActivated = false;

    @Column(nullable = false)
    private Long propertyId;

    public PgResident() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPgUniqueId() { return pgUniqueId; }
    public void setPgUniqueId(String pgUniqueId) { this.pgUniqueId = pgUniqueId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getWorkShift() { return workShift; }
    public void setWorkShift(String workShift) { this.workShift = workShift; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public String getSharingType() { return sharingType; }
    public void setSharingType(String sharingType) { this.sharingType = sharingType; }

    public String getRentCycle() { return rentCycle; }
    public void setRentCycle(String rentCycle) { this.rentCycle = rentCycle; }

    public boolean isWithFood() { return withFood; }
    public void setWithFood(boolean withFood) { this.withFood = withFood; }

    public double getBaseRent() { return baseRent; }
    public void setBaseRent(double baseRent) { this.baseRent = baseRent; }

    public double getFoodFee() { return foodFee; }
    public void setFoodFee(double foodFee) { this.foodFee = foodFee; }

    public double getTotalCycleFee() { return totalCycleFee; }
    public void setTotalCycleFee(double totalCycleFee) { this.totalCycleFee = totalCycleFee; }

    public double getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(double securityDeposit) { this.securityDeposit = securityDeposit; }

    public double getAdvancePaid() { return advancePaid; }
    public void setAdvancePaid(double advancePaid) { this.advancePaid = advancePaid; }

    public LocalDate getJoinDate() { return joinDate; }
    public void setJoinDate(LocalDate joinDate) { this.joinDate = joinDate; }

    public LocalDate getLeaveDate() { return leaveDate; }
    public void setLeaveDate(LocalDate leaveDate) { this.leaveDate = leaveDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String emergencyContactName) { this.emergencyContactName = emergencyContactName; }

    public String getEmergencyContactPhone() { return emergencyContactPhone; }
    public void setEmergencyContactPhone(String emergencyContactPhone) { this.emergencyContactPhone = emergencyContactPhone; }

    public String getIdProofName() { return idProofName; }
    public void setIdProofName(String idProofName) { this.idProofName = idProofName; }

    public String getIdProofData() { return idProofData; }
    public void setIdProofData(String idProofData) { this.idProofData = idProofData; }

    public boolean isAccountActivated() { return accountActivated; }
    public void setAccountActivated(boolean accountActivated) { this.accountActivated = accountActivated; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
}