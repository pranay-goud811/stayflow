package com.stayflow.stayflow.controller;

import com.stayflow.stayflow.entity.Floor;
import com.stayflow.stayflow.entity.Room;
import com.stayflow.stayflow.repository.FloorRepository;
import com.stayflow.stayflow.repository.RoomRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/building")
@CrossOrigin("*")
public class BuildingController {

    @Autowired
    private FloorRepository floorRepository;

    @Autowired
    private RoomRepository roomRepository;

    // --- FLOORS & INFRASTRUCTURE ---
    @GetMapping("/floors")
    public List<Floor> getFloors(@RequestParam Long propertyId) {
        return floorRepository.findByPropertyIdOrderByIdAsc(propertyId);
    }

    @PostMapping("/floors")
    public Floor addFloor(@RequestBody Floor floor) {
        return floorRepository.save(floor);
    }

    @PutMapping("/floors/{id}")
    public ResponseEntity<?> updateFloor(@PathVariable Long id, @RequestBody Floor updated) {
        Optional<Floor> opt = floorRepository.findByIdAndPropertyId(id, updated.getPropertyId());
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Floor f = opt.get();
        f.setFloorName(updated.getFloorName());
        f.setTotalFloorLights(updated.getTotalFloorLights());
        f.setWorkingFloorLights(updated.getWorkingFloorLights());
        f.setTotalCameras(updated.getTotalCameras());
        f.setWorkingCameras(updated.getWorkingCameras());
        return ResponseEntity.ok(floorRepository.save(f));
    }

    @DeleteMapping("/floors/{id}")
    public ResponseEntity<?> deleteFloor(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<Floor> opt = floorRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        floorRepository.delete(opt.get());
        return ResponseEntity.ok(Map.of("message", "Floor deleted"));
    }

    // --- ROOMS, FANS & LIGHTS ---
    @GetMapping("/rooms")
    public List<Room> getRooms(@RequestParam Long propertyId) {
        return roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
    }

    @PostMapping("/rooms")
    public Room addRoom(@RequestBody Room room) {
        if (room.getFloorId() != null) {
            floorRepository.findById(room.getFloorId()).ifPresent(f -> room.setFloorName(f.getFloorName()));
        }
        return roomRepository.save(room);
    }

    @PutMapping("/rooms/{id}")
    public ResponseEntity<?> updateRoom(@PathVariable Long id, @RequestBody Room updated) {
        Optional<Room> opt = roomRepository.findByIdAndPropertyId(id, updated.getPropertyId());
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Room r = opt.get();
        r.setRoomNumber(updated.getRoomNumber());
        r.setFloorId(updated.getFloorId());
        if (updated.getFloorId() != null) {
            floorRepository.findById(updated.getFloorId()).ifPresent(f -> r.setFloorName(f.getFloorName()));
        }
        if (updated.getSharingType() != null && !updated.getSharingType().isBlank()) {
            r.setSharingType(updated.getSharingType());
        }
        r.setBedCapacity(updated.getBedCapacity());
        r.setMonthlyFee(updated.getMonthlyFee());
        r.setTotalFans(updated.getTotalFans());
        r.setWorkingFans(updated.getWorkingFans());
        r.setTotalLights(updated.getTotalLights());
        r.setWorkingLights(updated.getWorkingLights());
        return ResponseEntity.ok(roomRepository.save(r));
    }

    @DeleteMapping("/rooms/{id}")
    public ResponseEntity<?> deleteRoom(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<Room> opt = roomRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        roomRepository.delete(opt.get());
        return ResponseEntity.ok(Map.of("message", "Room deleted"));
    }
}