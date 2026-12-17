package com.stayflow.stayflow.entity;

import com.stayflow.stayflow.service.AesEncryptorConverter;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "coliving_residents")
public class ColivingResident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String colivingUniqueId;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    @Convert(converter = AesEncryptorConverter.class)
    private String phone;

    private int age;
    private String profession;

    private String sleepSchedule = "EARLY_BIRD";
    private String dietPreference = "VEG";
    private String smokingHabit = "NON_SMOKER";
    private String personality = "QUIET";

    private Long roomId;
    private String roomNumber;
    private double monthlyFee;
    private double securityDeposit = 0.0;

    private LocalDate joinDate;
    private LocalDate leaveDate;
    private String status = "ACTIVE";

    private String idProofName;
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    @Convert(converter = AesEncryptorConverter.class)
    private String idProofData;

    private boolean accountActivated = false;

    @Column(nullable = false)
    private Long propertyId;

    public ColivingResident() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getColivingUniqueId() { return colivingUniqueId; }
    public void setColivingUniqueId(String colivingUniqueId) { this.colivingUniqueId = colivingUniqueId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public String getProfession() { return profession; }
    public void setProfession(String profession) { this.profession = profession; }

    public String getSleepSchedule() { return sleepSchedule; }
    public void setSleepSchedule(String sleepSchedule) { this.sleepSchedule = sleepSchedule; }

    public String getDietPreference() { return dietPreference; }
    public void setDietPreference(String dietPreference) { this.dietPreference = dietPreference; }

    public String getSmokingHabit() { return smokingHabit; }
    public void setSmokingHabit(String smokingHabit) { this.smokingHabit = smokingHabit; }

    public String getPersonality() { return personality; }
    public void setPersonality(String personality) { this.personality = personality; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public double getMonthlyFee() { return monthlyFee; }
    public void setMonthlyFee(double monthlyFee) { this.monthlyFee = monthlyFee; }

    public double getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(double securityDeposit) { this.securityDeposit = securityDeposit; }

    public LocalDate getJoinDate() { return joinDate; }
    public void setJoinDate(LocalDate joinDate) { this.joinDate = joinDate; }

    public LocalDate getLeaveDate() { return leaveDate; }
    public void setLeaveDate(LocalDate leaveDate) { this.leaveDate = leaveDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getIdProofName() { return idProofName; }
    public void setIdProofName(String idProofName) { this.idProofName = idProofName; }

    public String getIdProofData() { return idProofData; }
    public void setIdProofData(String idProofData) { this.idProofData = idProofData; }

    public boolean isAccountActivated() { return accountActivated; }
    public void setAccountActivated(boolean accountActivated) { this.accountActivated = accountActivated; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
}