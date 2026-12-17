package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.HotelFoodMenu;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HotelFoodMenuRepository extends JpaRepository<HotelFoodMenu, Long> {
    List<HotelFoodMenu> findByPropertyIdOrderByCategoryAsc(Long propertyId);
    Optional<HotelFoodMenu> findByIdAndPropertyId(Long id, Long propertyId);
}