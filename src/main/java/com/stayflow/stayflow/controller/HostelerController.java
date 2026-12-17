package com.stayflow.stayflow.controller;

import com.stayflow.stayflow.entity.Hosteler;
import com.stayflow.stayflow.entity.Room;
import com.stayflow.stayflow.repository.HostelerRepository;
import com.stayflow.stayflow.repository.RoomRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/hostelers")
@CrossOrigin("*")
public class HostelerController {

    @Autowired
    private HostelerRepository hostelerRepository;

    @Autowired
    private RoomRepository roomRepository;

    @GetMapping
    public List<Map<String, Object>> getHostelers(@RequestParam Long propertyId) {
        List<Hosteler> list = hostelerRepository.findByPropertyIdOrderByIdDesc(propertyId);
        List<Map<String, Object>> res = new ArrayList<>();

        for (Hosteler h : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", h.getId());
            m.put("hostelUniqueId", h.getHostelUniqueId());
            m.put("fullName", h.getFullName());
            m.put("email", h.getEmail());
            m.put("phone", h.getPhone());
            m.put("roomId", h.getRoomId());
            m.put("roomNumber", h.getRoomNumber());
            m.put("monthlyFee", h.getMonthlyFee());
            m.put("joinDate", h.getJoinDate());
            m.put("leaveDate", h.getLeaveDate());
            m.put("status", h.getStatus());
            m.put("parentName", h.getParentName());
            m.put("parentPhone", h.getParentPhone());
            m.put("parentEmail", h.getParentEmail());
            m.put("guardianName", h.getGuardianName());
            m.put("guardianPhone", h.getGuardianPhone());
            m.put("accountActivated", h.isAccountActivated());
            m.put("hasStudentProof", h.getStudentIdProofData() != null && !h.getStudentIdProofData().isEmpty());
            m.put("hasParentProof", h.getParentIdProofData() != null && !h.getParentIdProofData().isEmpty());
            res.add(m);
        }
        return res;
    }

    @PostMapping
    public ResponseEntity<?> admitHosteler(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        Long roomId = Long.valueOf(req.get("roomId").toString());

        Room room = roomRepository.findByIdAndPropertyId(roomId, propertyId)
                .orElseThrow(() -> new RuntimeException("Room not found!"));

        if (room.getOccupiedBeds() >= room.getBedCapacity()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Room " + room.getRoomNumber() + " is currently full. No vacant beds available."));
        }

        long count = hostelerRepository.countByPropertyId(propertyId) + 1;
        String uniqueId;
        do {
            uniqueId = "SF-" + propertyId + "-" + (100 + count++);
        } while (hostelerRepository.findByHostelUniqueId(uniqueId).isPresent());

        Hosteler h = new Hosteler();
        h.setHostelUniqueId(uniqueId);
        h.setFullName(req.get("fullName").toString());
        h.setEmail(req.get("email").toString().trim().toLowerCase());
        h.setPhone(req.get("phone").toString());
        h.setRoomId(room.getId());
        h.setRoomNumber(room.getRoomNumber());
        h.setMonthlyFee(req.get("monthlyFee") != null && !req.get("monthlyFee").toString().isBlank()
                ? Double.parseDouble(req.get("monthlyFee").toString())
                : room.getMonthlyFee());

        h.setJoinDate(req.get("joinDate") != null && !req.get("joinDate").toString().isBlank()
                ? LocalDate.parse(req.get("joinDate").toString())
                : LocalDate.now());

        if (req.get("leaveDate") != null && !req.get("leaveDate").toString().isBlank()) {
            h.setLeaveDate(LocalDate.parse(req.get("leaveDate").toString()));
        }

        h.setParentName(req.getOrDefault("parentName", "").toString());
        h.setParentPhone(req.getOrDefault("parentPhone", "").toString());
        h.setParentEmail(req.getOrDefault("parentEmail", "").toString());
        h.setGuardianName(req.getOrDefault("guardianName", "").toString());
        h.setGuardianPhone(req.getOrDefault("guardianPhone", "").toString());

        if (req.get("studentIdProofName") != null) h.setStudentIdProofName(req.get("studentIdProofName").toString());
        if (req.get("studentIdProofData") != null) h.setStudentIdProofData(req.get("studentIdProofData").toString());
        if (req.get("parentIdProofName") != null) h.setParentIdProofName(req.get("parentIdProofName").toString());
        if (req.get("parentIdProofData") != null) h.setParentIdProofData(req.get("parentIdProofData").toString());

        h.setStatus("ACTIVE");
        h.setPropertyId(propertyId);

        Hosteler saved = hostelerRepository.save(h);

        room.setOccupiedBeds(room.getOccupiedBeds() + 1);
        roomRepository.save(room);

        return ResponseEntity.ok(Map.of(
                "message", "Hosteler admitted successfully!",
                "hostelUniqueId", saved.getHostelUniqueId()
        ));
    }

    @GetMapping("/{id}/proofs")
    public ResponseEntity<?> getIdProofs(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<Hosteler> opt = hostelerRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Hosteler h = opt.get();
        Map<String, Object> res = new HashMap<>();
        res.put("fullName", h.getFullName());
        res.put("hostelUniqueId", h.getHostelUniqueId());
        res.put("studentIdProofName", h.getStudentIdProofName());
        res.put("studentIdProofData", h.getStudentIdProofData());
        res.put("parentIdProofName", h.getParentIdProofName());
        res.put("parentIdProofData", h.getParentIdProofData());
        return ResponseEntity.ok(res);
    }

    @PatchMapping("/{id}/vacate")
    public ResponseEntity<?> vacateHosteler(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<Hosteler> opt = hostelerRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Hosteler h = opt.get();
        if ("VACATED".equals(h.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Hosteler is already vacated."));
        }
        h.setStatus("VACATED");
        if (h.getLeaveDate() == null) {
            h.setLeaveDate(LocalDate.now());
        }
        hostelerRepository.save(h);

        if (h.getRoomId() != null) {
            roomRepository.findById(h.getRoomId()).ifPresent(r -> {
                r.setOccupiedBeds(Math.max(0, r.getOccupiedBeds() - 1));
                roomRepository.save(r);
            });
        }
        return ResponseEntity.ok(Map.of("message", "Hosteler vacated and bed is now available."));
    }
}