package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.Floor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FloorRepository extends JpaRepository<Floor, Long> {
    List<Floor> findByPropertyIdOrderByIdAsc(Long propertyId);
    Optional<Floor> findByIdAndPropertyId(Long id, Long propertyId);
}