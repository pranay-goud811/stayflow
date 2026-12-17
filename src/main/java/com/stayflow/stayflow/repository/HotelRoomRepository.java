package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.HotelRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HotelRoomRepository extends JpaRepository<HotelRoom, Long> {
    List<HotelRoom> findByPropertyIdOrderByRoomNumberAsc(Long propertyId);
    Optional<HotelRoom> findByIdAndPropertyId(Long id, Long propertyId);
}