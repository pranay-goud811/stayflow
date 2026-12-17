package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.ColivingEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ColivingEventRepository extends JpaRepository<ColivingEvent, Long> {
    List<ColivingEvent> findByPropertyIdOrderByEventDateAsc(Long propertyId);
    Optional<ColivingEvent> findByIdAndPropertyId(Long id, Long propertyId);
}