package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.PgResident;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PgResidentRepository extends JpaRepository<PgResident, Long> {
    List<PgResident> findByPropertyIdOrderByIdDesc(Long propertyId);
    List<PgResident> findByRoomIdAndPropertyIdAndStatus(Long roomId, Long propertyId, String status);
    Optional<PgResident> findByPgUniqueIdAndEmail(String pgUniqueId, String email);
    Optional<PgResident> findByPgUniqueId(String pgUniqueId);
    Optional<PgResident> findByIdAndPropertyId(Long id, Long propertyId);
    long countByPropertyId(Long propertyId);
}