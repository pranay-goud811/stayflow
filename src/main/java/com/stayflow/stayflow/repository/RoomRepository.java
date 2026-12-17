package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByPropertyIdOrderByRoomNumberAsc(Long propertyId);
    List<Room> findByFloorIdAndPropertyId(Long floorId, Long propertyId);
    Optional<Room> findByIdAndPropertyId(Long id, Long propertyId);
}