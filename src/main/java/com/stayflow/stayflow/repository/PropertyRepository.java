package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.Property;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PropertyRepository extends JpaRepository<Property, Long> {
    Optional<Property> findByEmailAndPropertyType(String email, String propertyType);
}