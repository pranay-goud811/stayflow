package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.MessMenu;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MessMenuRepository extends JpaRepository<MessMenu, Long> {
    Optional<MessMenu> findByPropertyIdAndMenuDate(Long propertyId, LocalDate menuDate);
    List<MessMenu> findByPropertyIdOrderByMenuDateDesc(Long propertyId);
}