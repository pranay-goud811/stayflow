package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.Worker;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WorkerRepository extends JpaRepository<Worker, Long> {
    List<Worker> findByPropertyIdOrderByIdDesc(Long propertyId);
    Optional<Worker> findByIdAndPropertyId(Long id, Long propertyId);
}