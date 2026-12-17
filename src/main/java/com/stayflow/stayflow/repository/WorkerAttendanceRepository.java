package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.WorkerAttendance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WorkerAttendanceRepository extends JpaRepository<WorkerAttendance, Long> {
    List<WorkerAttendance> findByPropertyIdAndAttendanceDateOrderByIdDesc(Long propertyId, LocalDate attendanceDate);
    Optional<WorkerAttendance> findByWorkerIdAndAttendanceDate(Long workerId, LocalDate attendanceDate);
    List<WorkerAttendance> findByWorkerIdOrderByAttendanceDateDesc(Long workerId);
    List<WorkerAttendance> findByPropertyIdOrderByAttendanceDateDesc(Long propertyId);
}