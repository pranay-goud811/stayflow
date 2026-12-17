package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.ColivingResident;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ColivingResidentRepository extends JpaRepository<ColivingResident, Long> {
    List<ColivingResident> findByPropertyIdOrderByIdDesc(Long propertyId);
    List<ColivingResident> findByRoomIdAndPropertyIdAndStatus(Long roomId, Long propertyId, String status);
    Optional<ColivingResident> findByColivingUniqueIdAndEmail(String colivingUniqueId, String email);
    Optional<ColivingResident> findByColivingUniqueId(String colivingUniqueId);
    Optional<ColivingResident> findByIdAndPropertyId(Long id, Long propertyId);
    long countByPropertyId(Long propertyId);
}