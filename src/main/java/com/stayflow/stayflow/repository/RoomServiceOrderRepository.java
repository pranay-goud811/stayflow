package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.RoomServiceOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RoomServiceOrderRepository extends JpaRepository<RoomServiceOrder, Long> {
    List<RoomServiceOrder> findByPropertyIdOrderByOrderedAtDesc(Long propertyId);
    List<RoomServiceOrder> findByBookingIdOrderByOrderedAtDesc(Long bookingId);
    Optional<RoomServiceOrder> findByIdAndPropertyId(Long id, Long propertyId);
    long countByPropertyId(Long propertyId);
}