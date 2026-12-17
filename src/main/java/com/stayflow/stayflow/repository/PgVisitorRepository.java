package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.PgVisitor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PgVisitorRepository extends JpaRepository<PgVisitor, Long> {
    List<PgVisitor> findByPropertyIdOrderByEntryTimeDesc(Long propertyId);
    List<PgVisitor> findByResidentIdOrderByEntryTimeDesc(Long residentId);
    Optional<PgVisitor> findByIdAndPropertyId(Long id, Long propertyId);
}