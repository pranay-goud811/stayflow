package com.stayflow.stayflow.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "worker_attendance")
public class WorkerAttendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long workerId;

    private String workerName;
    private String workerRole;

    @Column(nullable = false)
    private LocalDate attendanceDate;

    // PRESENT, ABSENT, HALF_DAY
    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Long propertyId;

    public WorkerAttendance() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getWorkerId() { return workerId; }
    public void setWorkerId(Long workerId) { this.workerId = workerId; }

    public String getWorkerName() { return workerName; }
    public void setWorkerName(String workerName) { this.workerName = workerName; }

    public String getWorkerRole() { return workerRole; }
    public void setWorkerRole(String workerRole) { this.workerRole = workerRole; }

    public LocalDate getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(LocalDate attendanceDate) { this.attendanceDate = attendanceDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
}