package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.MaintenanceTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MaintenanceTicketRepository extends JpaRepository<MaintenanceTicket, Long> {
    List<MaintenanceTicket> findByPropertyIdOrderByCreatedAtDesc(Long propertyId);
    List<MaintenanceTicket> findByResidentIdOrderByCreatedAtDesc(Long residentId);
    Optional<MaintenanceTicket> findByIdAndPropertyId(Long id, Long propertyId);
    long countByPropertyId(Long propertyId);
}