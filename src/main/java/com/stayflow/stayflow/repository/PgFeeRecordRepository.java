package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.PgFeeRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PgFeeRecordRepository extends JpaRepository<PgFeeRecord, Long> {
    List<PgFeeRecord> findByPropertyIdOrderByIdDesc(Long propertyId);
    List<PgFeeRecord> findByResidentIdOrderByIdDesc(Long residentId);
    List<PgFeeRecord> findByPropertyIdAndBillingMonthAndBillingYearOrderByIdDesc(Long propertyId, int billingMonth, int billingYear);
    List<PgFeeRecord> findByPropertyIdAndBillingYearOrderByIdDesc(Long propertyId, int billingYear);
    Optional<PgFeeRecord> findByIdAndPropertyId(Long id, Long propertyId);
    long countByPropertyId(Long propertyId);
}