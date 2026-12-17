package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.Hosteler;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HostelerRepository extends JpaRepository<Hosteler, Long> {
    List<Hosteler> findByPropertyIdOrderByIdDesc(Long propertyId);
    List<Hosteler> findByRoomIdAndPropertyIdAndStatus(Long roomId, Long propertyId, String status);
    Optional<Hosteler> findByHostelUniqueIdAndEmail(String hostelUniqueId, String email);
    Optional<Hosteler> findByHostelUniqueId(String hostelUniqueId);
    Optional<Hosteler> findByIdAndPropertyId(Long id, Long propertyId);
    long countByPropertyId(Long propertyId);
}