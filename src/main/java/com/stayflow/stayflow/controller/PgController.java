package com.stayflow.stayflow.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.stayflow.stayflow.entity.Floor;
import com.stayflow.stayflow.entity.FoodReview;
import com.stayflow.stayflow.entity.MessMenu;
import com.stayflow.stayflow.entity.PgFeeRecord;
import com.stayflow.stayflow.entity.PgResident;
import com.stayflow.stayflow.entity.PgVisitor;
import com.stayflow.stayflow.entity.Property;
import com.stayflow.stayflow.entity.Room;
import com.stayflow.stayflow.repository.FloorRepository;
import com.stayflow.stayflow.repository.FoodReviewRepository;
import com.stayflow.stayflow.repository.MessMenuRepository;
import com.stayflow.stayflow.repository.PgFeeRecordRepository;
import com.stayflow.stayflow.repository.PgResidentRepository;
import com.stayflow.stayflow.repository.PgVisitorRepository;
import com.stayflow.stayflow.repository.PropertyRepository;
import com.stayflow.stayflow.repository.RoomRepository;
import com.stayflow.stayflow.service.EmailService;

@RestController
@RequestMapping("/api/pg")
@CrossOrigin("*")
public class PgController {

    @Autowired private PropertyRepository propertyRepository;
    @Autowired private FloorRepository floorRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private PgResidentRepository pgResidentRepository;
    @Autowired private PgFeeRecordRepository pgFeeRecordRepository;
    @Autowired private PgVisitorRepository pgVisitorRepository;
    @Autowired private MessMenuRepository messMenuRepository;
    @Autowired private FoodReviewRepository foodReviewRepository;
    @Autowired private EmailService emailService;

    // 1. Check Work Shift Compatibility Before Room Allotment
    @GetMapping("/rooms/check-shift")
    public Map<String, Object> checkShiftConflict(
            @RequestParam Long propertyId,
            @RequestParam Long roomId,
            @RequestParam String workShift) {

        List<PgResident> currentMates = pgResidentRepository.findByRoomIdAndPropertyIdAndStatus(roomId, propertyId, "ACTIVE");
        long oppositeCount = currentMates.stream()
                .filter(m -> !m.getWorkShift().equalsIgnoreCase(workShift))
                .count();

        if (oppositeCount > 0) {
            String existingShift = "NIGHT_SHIFT".equals(workShift) ? "Day Shift" : "Night Shift";
            return Map.of(
                    "conflict", true,
                    "warning", "Shift Alert: This room currently has " + oppositeCount + " " + existingShift
                            + " resident(s). Mixing Day & Night shifts may cause sleep disturbance."
            );
        }
        return Map.of("conflict", false, "warning", "Shift compatible! All roommates match this schedule.");
    }

    // 2. PG Residents CRUD
    @GetMapping("/residents")
    public List<Map<String, Object>> getResidents(@RequestParam Long propertyId) {
        List<PgResident> list = pgResidentRepository.findByPropertyIdOrderByIdDesc(propertyId);
        List<Map<String, Object>> res = new ArrayList<>();
        for (PgResident r : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("pgUniqueId", r.getPgUniqueId());
            m.put("fullName", r.getFullName());
            m.put("email", r.getEmail());
            m.put("phone", r.getPhone());
            m.put("companyName", r.getCompanyName());
            m.put("workShift", r.getWorkShift());
            m.put("roomNumber", r.getRoomNumber());
            m.put("sharingType", r.getSharingType());
            m.put("rentCycle", r.getRentCycle());
            m.put("withFood", r.isWithFood());
            m.put("baseRent", r.getBaseRent());
            m.put("foodFee", r.getFoodFee());
            m.put("totalCycleFee", r.getTotalCycleFee());
            m.put("securityDeposit", r.getSecurityDeposit());
            m.put("advancePaid", r.getAdvancePaid());
            m.put("joinDate", r.getJoinDate());
            m.put("leaveDate", r.getLeaveDate());
            m.put("status", r.getStatus());
            m.put("emergencyContactName", r.getEmergencyContactName());
            m.put("emergencyContactPhone", r.getEmergencyContactPhone());
            m.put("accountActivated", r.isAccountActivated());
            res.add(m);
        }
        return res;
    }

    @PostMapping("/residents")
    public ResponseEntity<?> admitPgResident(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        Long roomId = Long.valueOf(req.get("roomId").toString());

        Room room = roomRepository.findByIdAndPropertyId(roomId, propertyId)
                .orElseThrow(() -> new RuntimeException("Room not found!"));

        if (room.getOccupiedBeds() >= room.getBedCapacity()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Room " + room.getRoomNumber() + " is full. No vacant beds available."));
        }

        long count = pgResidentRepository.countByPropertyId(propertyId) + 1;
        String uniqueId;
        do {
            uniqueId = "PG-" + propertyId + "-" + (100 + count++);
        } while (pgResidentRepository.findByPgUniqueId(uniqueId).isPresent());

        boolean withFood = Boolean.parseBoolean(req.get("withFood").toString());
        double baseRent = Double.parseDouble(req.get("baseRent").toString());
        double foodFee = withFood && req.get("foodFee") != null && !req.get("foodFee").toString().isBlank()
                ? Double.parseDouble(req.get("foodFee").toString()) : 0.0;

        PgResident r = new PgResident();
        r.setPgUniqueId(uniqueId);
        r.setFullName(req.get("fullName").toString());
        r.setEmail(req.get("email").toString().trim().toLowerCase());
        r.setPhone(req.get("phone").toString());
        r.setCompanyName(req.getOrDefault("companyName", "Working Professional").toString());
        r.setWorkShift(req.getOrDefault("workShift", "DAY_SHIFT").toString());
        r.setRoomId(room.getId());
        r.setRoomNumber(room.getRoomNumber());
        r.setSharingType(room.getSharingType());
        r.setRentCycle(req.getOrDefault("rentCycle", "MONTHLY").toString());
        r.setWithFood(withFood);
        r.setBaseRent(baseRent);
        r.setFoodFee(foodFee);
        r.setTotalCycleFee(round2(baseRent + foodFee));
        r.setSecurityDeposit(req.get("securityDeposit") != null && !req.get("securityDeposit").toString().isBlank()
                ? Double.parseDouble(req.get("securityDeposit").toString()) : 0.0);
        r.setAdvancePaid(req.get("advancePaid") != null && !req.get("advancePaid").toString().isBlank()
                ? Double.parseDouble(req.get("advancePaid").toString()) : 0.0);
        r.setJoinDate(req.get("joinDate") != null && !req.get("joinDate").toString().isBlank()
                ? LocalDate.parse(req.get("joinDate").toString()) : LocalDate.now());
        if (req.get("leaveDate") != null && !req.get("leaveDate").toString().isBlank()) {
            r.setLeaveDate(LocalDate.parse(req.get("leaveDate").toString()));
        }
        r.setEmergencyContactName(req.getOrDefault("emergencyContactName", "").toString());
        r.setEmergencyContactPhone(req.getOrDefault("emergencyContactPhone", "").toString());
        if (req.get("idProofName") != null) r.setIdProofName(req.get("idProofName").toString());
        if (req.get("idProofData") != null) r.setIdProofData(req.get("idProofData").toString());
        r.setStatus("ACTIVE");
        r.setPropertyId(propertyId);

        PgResident saved = pgResidentRepository.save(r);
        room.setOccupiedBeds(room.getOccupiedBeds() + 1);
        roomRepository.save(room);

        return ResponseEntity.ok(Map.of(
                "message", "PG Resident admitted successfully!",
                "pgUniqueId", saved.getPgUniqueId()
        ));
    }

    @GetMapping("/residents/{id}/proof")
    public ResponseEntity<?> getResidentProof(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<PgResident> opt = pgResidentRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        PgResident r = opt.get();
        return ResponseEntity.ok(Map.of(
                "fullName", r.getFullName(),
                "pgUniqueId", r.getPgUniqueId(),
                "idProofName", r.getIdProofName() != null ? r.getIdProofName() : "",
                "idProofData", r.getIdProofData() != null ? r.getIdProofData() : ""
        ));
    }

    @PatchMapping("/residents/{id}/vacate")
    public ResponseEntity<?> vacateResident(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<PgResident> opt = pgResidentRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        PgResident r = opt.get();
        if ("VACATED".equals(r.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Resident is already vacated."));
        }
        r.setStatus("VACATED");
        if (r.getLeaveDate() == null) r.setLeaveDate(LocalDate.now());
        pgResidentRepository.save(r);

        if (r.getRoomId() != null) {
            roomRepository.findById(r.getRoomId()).ifPresent(rm -> {
                rm.setOccupiedBeds(Math.max(0, rm.getOccupiedBeds() - 1));
                roomRepository.save(rm);
            });
        }
        return ResponseEntity.ok(Map.of("message", "PG Resident vacated and bed is now available."));
    }

    // 3. Flexible PG Fees (Monthly & 15-Days + Food Optional + Carry-Forward Dues)
    @GetMapping("/fees")
    public Map<String, Object> getPgFees(
            @RequestParam Long propertyId,
            @RequestParam(required = false, defaultValue = "0") int month,
            @RequestParam(required = false, defaultValue = "0") int year) {

        List<PgFeeRecord> records;
        if (month > 0 && year > 0) {
            records = pgFeeRecordRepository.findByPropertyIdAndBillingMonthAndBillingYearOrderByIdDesc(propertyId, month, year);
        } else if (year > 0) {
            records = pgFeeRecordRepository.findByPropertyIdAndBillingYearOrderByIdDesc(propertyId, year);
        } else {
            records = pgFeeRecordRepository.findByPropertyIdOrderByIdDesc(propertyId);
        }

        int paidCount = 0, unpaidCount = 0;
        double collected = 0.0, pending = 0.0;
        for (PgFeeRecord f : records) {
            collected += f.getPaidAmount();
            if ("PAID".equals(f.getStatus())) paidCount++;
            else if ("PENDING".equals(f.getStatus()) || "PARTIAL".equals(f.getStatus())) {
                unpaidCount++;
                pending += f.getPendingAmount();
            }
        }
        return Map.of(
                "records", records,
                "paidCount", paidCount,
                "unpaidCount", unpaidCount,
                "totalCollected", round2(collected),
                "totalPending", round2(pending)
        );
    }

    @PostMapping("/fees/generate")
    @Transactional
    public ResponseEntity<?> generatePgFees(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        int month = Integer.parseInt(req.get("month").toString());
        int year = Integer.parseInt(req.get("year").toString());
        String cyclePeriod = req.getOrDefault("cyclePeriod", "FULL_MONTH").toString(); // FULL_MONTH, FIRST_HALF, SECOND_HALF

        Property prop = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new RuntimeException("Property not found"));

        List<PgResident> activeList = pgResidentRepository.findByPropertyIdOrderByIdDesc(propertyId)
                .stream().filter(r -> "ACTIVE".equals(r.getStatus())).toList();

        String monthStr = Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        String label = switch (cyclePeriod) {
            case "FIRST_HALF" -> monthStr + " 1-15, " + year;
            case "SECOND_HALF" -> monthStr + " 16-30, " + year;
            default -> monthStr + " " + year;
        };

        int dueDay = switch (cyclePeriod) {
            case "FIRST_HALF" -> 5;
            case "SECOND_HALF" -> 20;
            default -> Math.min(Math.max(prop.getDueDayOfMonth(), 1), 28);
        };
        LocalDate dueDate = LocalDate.of(year, month, dueDay);

        int countGenerated = 0;
        long billSeq = pgFeeRecordRepository.countByPropertyId(propertyId);

        for (PgResident r : activeList) {
            // Match cycle: 15_DAYS residents get bills on FIRST_HALF / SECOND_HALF; MONTHLY get FULL_MONTH
            if ("15_DAYS".equals(r.getRentCycle()) && "FULL_MONTH".equals(cyclePeriod)) continue;
            if ("MONTHLY".equals(r.getRentCycle()) && !"FULL_MONTH".equals(cyclePeriod)) continue;

            List<PgFeeRecord> history = pgFeeRecordRepository.findByResidentIdOrderByIdDesc(r.getId());
            boolean alreadyExists = history.stream().anyMatch(f -> label.equals(f.getCycleLabel()));
            if (alreadyExists) continue;

            double previousDue = 0.0;
            for (PgFeeRecord old : history) {
                if (old.getPendingAmount() > 0 && !"CARRIED_FORWARD".equals(old.getStatus())) {
                    previousDue += old.getPendingAmount();
                    old.setPendingAmount(0.0);
                    old.setStatus("CARRIED_FORWARD");
                    pgFeeRecordRepository.save(old);
                }
            }

            double rent = r.getBaseRent();
            double food = r.isWithFood() ? r.getFoodFee() : 0.0;
            double total = round2(rent + food + previousDue);

            PgFeeRecord bill = new PgFeeRecord();
            bill.setBillNumber("PGF-" + (1001 + billSeq++));
            bill.setResidentId(r.getId());
            bill.setPgUniqueId(r.getPgUniqueId());
            bill.setResidentName(r.getFullName());
            bill.setRoomNumber(r.getRoomNumber());
            bill.setRentCycle(r.getRentCycle());
            bill.setCycleLabel(label);
            bill.setBillingMonth(month);
            bill.setBillingYear(year);
            bill.setRoomRent(round2(rent));
            bill.setFoodCharge(round2(food));
            bill.setPreviousDue(round2(previousDue));
            bill.setTotalPayable(total);
            bill.setPaidAmount(0.0);
            bill.setPendingAmount(total);
            bill.setStatus("PENDING");
            bill.setPaymentMode("NONE");
            bill.setDueDate(dueDate);
            bill.setPropertyId(propertyId);
            pgFeeRecordRepository.save(bill);
            countGenerated++;
        }

        return ResponseEntity.ok(Map.of("message", countGenerated + " PG rent bills generated for " + label + "!"));
    }

    @PostMapping("/fees/{id}/pay")
    @Transactional
    public ResponseEntity<?> payPgFee(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        double amount = Double.parseDouble(req.get("amount").toString());
        String mode = req.get("paymentMode").toString();

        PgFeeRecord bill = pgFeeRecordRepository.findByIdAndPropertyId(id, propertyId)
                .orElseThrow(() -> new RuntimeException("Fee record not found!"));
        if (amount <= 0) return ResponseEntity.badRequest().body(Map.of("error", "Payment amount must be greater than zero."));

        double newPaid = round2(bill.getPaidAmount() + amount);
        double newPending = round2(Math.max(0.0, bill.getTotalPayable() - newPaid));
        bill.setPaidAmount(newPaid);
        bill.setPendingAmount(newPending);
        bill.setPaymentMode(mode);
        bill.setPaidDate(LocalDate.now());
        bill.setStatus(newPending <= 0.0 ? "PAID" : "PARTIAL");
        return ResponseEntity.ok(pgFeeRecordRepository.save(bill));
    }

    @PostMapping("/fees/{id}/alert")
    public ResponseEntity<?> sendPgAlert(@PathVariable Long id, @RequestParam Long propertyId) {
        PgFeeRecord bill = pgFeeRecordRepository.findByIdAndPropertyId(id, propertyId)
                .orElseThrow(() -> new RuntimeException("Fee record not found!"));
        PgResident r = pgResidentRepository.findByIdAndPropertyId(bill.getResidentId(), propertyId)
                .orElseThrow(() -> new RuntimeException("Resident not found!"));
        Property prop = propertyRepository.findById(propertyId).orElse(null);
        String pgName = prop != null ? prop.getPropertyName() : "StayFlow PG";

        String subject = "⚠️ PG Rent Reminder (" + bill.getCycleLabel() + ") - " + pgName;
        String msg = "Dear " + r.getFullName() + " (ID: " + r.getPgUniqueId() + ", Room: " + r.getRoomNumber() + "),\n\n"
                + "Your PG rent for " + bill.getCycleLabel() + " at " + pgName + " is pending.\n\n"
                + "• Room Rent: Rs." + bill.getRoomRent() + "\n"
                + "• Food Charge: Rs." + bill.getFoodCharge() + "\n"
                + "• Previous Unpaid Due: Rs." + bill.getPreviousDue() + "\n"
                + "• Already Paid: Rs." + bill.getPaidAmount() + "\n"
                + "• TOTAL PENDING DUE: Rs." + bill.getPendingAmount() + "\n"
                + "• Due Date: " + bill.getDueDate() + "\n\n"
                + "Please complete payment at the earliest.\nRegards,\n" + pgName;

        boolean emailed = emailService.sendEmail(r.getEmail(), subject, msg);
        return ResponseEntity.ok(Map.of(
                "alertText", msg,
                "residentPhone", r.getPhone(),
                "emergencyPhone", r.getEmergencyContactPhone() != null ? r.getEmergencyContactPhone() : "",
                "residentEmail", r.getEmail(),
                "emailed", emailed
        ));
    }

    // 4. Visitors & Gate Entry Log
    @GetMapping("/visitors")
    public List<PgVisitor> getVisitors(@RequestParam Long propertyId) {
        return pgVisitorRepository.findByPropertyIdOrderByEntryTimeDesc(propertyId);
    }

    @PostMapping("/visitors")
    public ResponseEntity<?> logVisitor(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        Long residentId = Long.valueOf(req.get("residentId").toString());
        PgResident r = pgResidentRepository.findByIdAndPropertyId(residentId, propertyId)
                .orElseThrow(() -> new RuntimeException("Resident not found!"));

        PgVisitor v = new PgVisitor();
        v.setResidentId(r.getId());
        v.setResidentName(r.getFullName());
        v.setRoomNumber(r.getRoomNumber());
        v.setVisitorName(req.get("visitorName").toString());
        v.setVisitorPhone(req.get("visitorPhone").toString());
        v.setPurpose(req.get("purpose").toString());
        v.setAllowedUntil(req.getOrDefault("allowedUntil", "09:00 PM").toString());
        v.setEntryTime(LocalDateTime.now());
        v.setStatus("INSIDE");
        v.setPropertyId(propertyId);
        return ResponseEntity.ok(pgVisitorRepository.save(v));
    }

    @PatchMapping("/visitors/{id}/exit")
    public ResponseEntity<?> markVisitorExit(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<PgVisitor> opt = pgVisitorRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        PgVisitor v = opt.get();
        v.setExitTime(LocalDateTime.now());
        v.setStatus("EXITED");
        return ResponseEntity.ok(pgVisitorRepository.save(v));
    }

    // 5. PG Owner Dashboard
    @GetMapping("/owner-dashboard/{propertyId}")
    public Map<String, Object> getPgOwnerDashboard(
            @PathVariable Long propertyId,
            @RequestParam(required = false, defaultValue = "0") int month,
            @RequestParam(required = false, defaultValue = "0") int year) {

        List<Floor> floors = floorRepository.findByPropertyIdOrderByIdAsc(propertyId);
        List<Room> rooms = roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
        List<PgResident> activeRes = pgResidentRepository.findByPropertyIdOrderByIdDesc(propertyId)
                .stream().filter(r -> "ACTIVE".equals(r.getStatus())).toList();

        int totalBeds = 0, occupiedBeds = 0;
        int totalFans = 0, workingFans = 0, totalRoomLights = 0, workingRoomLights = 0;
        int totalFloorLights = 0, workingFloorLights = 0, totalCameras = 0, workingCameras = 0;
        List<String> infraIssues = new ArrayList<>();

        for (Floor f : floors) {
            totalFloorLights += f.getTotalFloorLights();
            workingFloorLights += f.getWorkingFloorLights();
            totalCameras += f.getTotalCameras();
            workingCameras += f.getWorkingCameras();
            if (f.getWorkingFloorLights() < f.getTotalFloorLights()) infraIssues.add(f.getFloorName() + ": Faulty Floor Light(s)");
            if (f.getWorkingCameras() < f.getTotalCameras()) infraIssues.add(f.getFloorName() + ": Offline Camera(s)");
        }
        for (Room r : rooms) {
            totalBeds += r.getBedCapacity();
            occupiedBeds += r.getOccupiedBeds();
            totalFans += r.getTotalFans();
            workingFans += r.getWorkingFans();
            totalRoomLights += r.getTotalLights();
            workingRoomLights += r.getWorkingLights();
            if (r.getWorkingFans() < r.getTotalFans()) infraIssues.add("Room " + r.getRoomNumber() + ": Faulty Fan(s)");
            if (r.getWorkingLights() < r.getTotalLights()) infraIssues.add("Room " + r.getRoomNumber() + ": Faulty Light(s)");
        }

        long dayShiftCount = activeRes.stream().filter(r -> "DAY_SHIFT".equals(r.getWorkShift())).count();
        long nightShiftCount = activeRes.stream().filter(r -> "NIGHT_SHIFT".equals(r.getWorkShift())).count();
        long withFoodCount = activeRes.stream().filter(PgResident::isWithFood).count();
        double totalDepositsHeld = activeRes.stream().mapToDouble(PgResident::getSecurityDeposit).sum();

        List<PgFeeRecord> fees = (month > 0 && year > 0)
                ? pgFeeRecordRepository.findByPropertyIdAndBillingMonthAndBillingYearOrderByIdDesc(propertyId, month, year)
                : (year > 0 ? pgFeeRecordRepository.findByPropertyIdAndBillingYearOrderByIdDesc(propertyId, year)
                : pgFeeRecordRepository.findByPropertyIdOrderByIdDesc(propertyId));

        int paidCount = 0, unpaidCount = 0;
        double collected = 0.0, pending = 0.0;
        for (PgFeeRecord f : fees) {
            collected += f.getPaidAmount();
            if ("PAID".equals(f.getStatus())) paidCount++;
            else if ("PENDING".equals(f.getStatus()) || "PARTIAL".equals(f.getStatus())) {
                unpaidCount++;
                pending += f.getPendingAmount();
            }
        }

        long visitorsInside = pgVisitorRepository.findByPropertyIdOrderByEntryTimeDesc(propertyId)
                .stream().filter(v -> "INSIDE".equals(v.getStatus())).count();
        List<FoodReview> reviews = foodReviewRepository.findByPropertyIdOrderByCreatedAtDesc(propertyId);
        double avgFood = reviews.stream().mapToInt(FoodReview::getRating).average().orElse(0.0);

        Map<String, Object> res = new HashMap<>();
        res.put("totalRooms", rooms.size());
        res.put("totalBeds", totalBeds);
        res.put("occupiedBeds", occupiedBeds);
        res.put("vacantBeds", Math.max(0, totalBeds - occupiedBeds));
        res.put("dayShiftCount", dayShiftCount);
        res.put("nightShiftCount", nightShiftCount);
        res.put("withFoodCount", withFoodCount);
        res.put("totalDepositsHeld", round2(totalDepositsHeld));
        res.put("visitorsInside", visitorsInside);
        res.put("paidCount", paidCount);
        res.put("unpaidCount", unpaidCount);
        res.put("totalCollected", round2(collected));
        res.put("totalPending", round2(pending));
        res.put("workingFans", workingFans);
        res.put("totalFans", totalFans);
        res.put("workingRoomLights", workingRoomLights);
        res.put("totalRoomLights", totalRoomLights);
        res.put("workingFloorLights", workingFloorLights);
        res.put("totalFloorLights", totalFloorLights);
        res.put("workingCameras", workingCameras);
        res.put("totalCameras", totalCameras);
        res.put("infraIssues", infraIssues);
        res.put("avgFoodRating", Math.round(avgFood * 10.0) / 10.0);
        res.put("recentReviews", reviews.size() > 5 ? reviews.subList(0, 5) : reviews);
        return res;
    }

   
    @GetMapping("/resident-dashboard/{residentId}")
    public ResponseEntity<?> getPgResidentDashboard(@PathVariable Long residentId) {
        Optional<PgResident> opt = pgResidentRepository.findById(residentId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        PgResident me = opt.get();
        Property prop = propertyRepository.findById(me.getPropertyId()).orElse(null);
        Room room = me.getRoomId() != null ? roomRepository.findById(me.getRoomId()).orElse(null) : null;

        List<Map<String, String>> roommates = new ArrayList<>();
        if (me.getRoomId() != null) {
            for (PgResident mate : pgResidentRepository.findByRoomIdAndPropertyIdAndStatus(me.getRoomId(), me.getPropertyId(), "ACTIVE")) {
                if (!mate.getId().equals(me.getId())) {
                    roommates.add(Map.of(
                            "fullName", mate.getFullName(),
                            "phone", mate.getPhone(),
                            "companyName", mate.getCompanyName() != null ? mate.getCompanyName() : "",
                            "workShift", mate.getWorkShift()
                    ));
                }
            }
        }

        MessMenu todayMenu = null;
        if (me.isWithFood()) {
            todayMenu = messMenuRepository.findByPropertyIdAndMenuDate(me.getPropertyId(), LocalDate.now())
                    .orElseGet(() -> {
                        List<MessMenu> all = messMenuRepository.findByPropertyIdOrderByMenuDateDesc(me.getPropertyId());
                        return all.isEmpty() ? null : all.get(0);
                    });
        }

        List<PgFeeRecord> myFees = pgFeeRecordRepository.findByResidentIdOrderByIdDesc(me.getId());
        double pending = 0.0, paid = 0.0;
        boolean redAlert = false;
        String redAlertMsg = "";
        LocalDate today = LocalDate.now();

        for (PgFeeRecord f : myFees) {
            paid += f.getPaidAmount();
            if ("PENDING".equals(f.getStatus()) || "PARTIAL".equals(f.getStatus())) {
                pending += f.getPendingAmount();
                if (f.getDueDate() != null && !today.isBefore(f.getDueDate().minusDays(4))) {
                    redAlert = true;
                    redAlertMsg = "🚨 RENT DUE ALERT: Rs." + f.getPendingAmount() + " for " + f.getCycleLabel() + " is due by " + f.getDueDate() + "!";
                }
            }
        }

        List<PgVisitor> myVisitors = pgVisitorRepository.findByResidentIdOrderByEntryTimeDesc(me.getId());

        Map<String, Object> res = new HashMap<>();
        res.put("resident", Map.ofEntries(
                Map.entry("id", me.getId()),
                Map.entry("pgUniqueId", me.getPgUniqueId()),
                Map.entry("fullName", me.getFullName()),
                Map.entry("companyName", me.getCompanyName() != null ? me.getCompanyName() : ""),
                Map.entry("workShift", me.getWorkShift()),
                Map.entry("roomNumber", me.getRoomNumber()),
                Map.entry("sharingType", me.getSharingType() != null ? me.getSharingType() : ""),
                Map.entry("rentCycle", me.getRentCycle()),
                Map.entry("withFood", me.isWithFood()),
                Map.entry("totalCycleFee", me.getTotalCycleFee()),
                Map.entry("securityDeposit", me.getSecurityDeposit()),
                Map.entry("advancePaid", me.getAdvancePaid()),
                Map.entry("joinDate", me.getJoinDate())
        ));
        res.put("property", prop);
        res.put("room", room);
        res.put("roommates", roommates);
        res.put("todayMenu", todayMenu);
        res.put("fees", myFees);
        res.put("visitors", myVisitors);
        res.put("totalPending", round2(pending));
        res.put("totalPaid", round2(paid));
        res.put("redAlert", redAlert);
        res.put("redAlertMsg", redAlertMsg);
        return ResponseEntity.ok(res);
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}