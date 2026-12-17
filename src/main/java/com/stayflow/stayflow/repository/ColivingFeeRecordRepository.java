package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.ColivingFeeRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ColivingFeeRecordRepository extends JpaRepository<ColivingFeeRecord, Long> {
    List<ColivingFeeRecord> findByPropertyIdOrderByIdDesc(Long propertyId);
    List<ColivingFeeRecord> findByResidentIdOrderByBillingYearDescBillingMonthDesc(Long residentId);
    List<ColivingFeeRecord> findByPropertyIdAndBillingMonthAndBillingYearOrderByIdDesc(Long propertyId, int billingMonth, int billingYear);
    List<ColivingFeeRecord> findByPropertyIdAndBillingYearOrderByIdDesc(Long propertyId, int billingYear);
    Optional<ColivingFeeRecord> findByResidentIdAndBillingMonthAndBillingYear(Long residentId, int billingMonth, int billingYear);
    Optional<ColivingFeeRecord> findByIdAndPropertyId(Long id, Long propertyId);
    long countByPropertyId(Long propertyId);
}