package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.FeeRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FeeRecordRepository extends JpaRepository<FeeRecord, Long> {
    List<FeeRecord> findByPropertyIdOrderByIdDesc(Long propertyId);
    List<FeeRecord> findByHostelerIdOrderByBillingYearDescBillingMonthDesc(Long hostelerId);
    List<FeeRecord> findByPropertyIdAndBillingMonthAndBillingYearOrderByIdDesc(Long propertyId, int billingMonth, int billingYear);
    List<FeeRecord> findByPropertyIdAndBillingYearOrderByIdDesc(Long propertyId, int billingYear);
    Optional<FeeRecord> findByHostelerIdAndBillingMonthAndBillingYear(Long hostelerId, int billingMonth, int billingYear);
    Optional<FeeRecord> findByIdAndPropertyId(Long id, Long propertyId);
    long countByPropertyId(Long propertyId);
}