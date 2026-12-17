package com.stayflow.stayflow.controller;

import java.time.LocalDate;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.stayflow.stayflow.entity.AmenityBooking;
import com.stayflow.stayflow.entity.ColivingEvent;
import com.stayflow.stayflow.entity.ColivingFeeRecord;
import com.stayflow.stayflow.entity.ColivingResident;
import com.stayflow.stayflow.entity.MaintenanceTicket;
import com.stayflow.stayflow.entity.Property;
import com.stayflow.stayflow.entity.Room;
import com.stayflow.stayflow.repository.AmenityBookingRepository;
import com.stayflow.stayflow.repository.ColivingEventRepository;
import com.stayflow.stayflow.repository.ColivingFeeRecordRepository;
import com.stayflow.stayflow.repository.ColivingResidentRepository;
import com.stayflow.stayflow.repository.MaintenanceTicketRepository;
import com.stayflow.stayflow.repository.PropertyRepository;
import com.stayflow.stayflow.repository.RoomRepository;
import com.stayflow.stayflow.service.EmailService;

@RestController
@RequestMapping("/api/coliving")
@CrossOrigin("*")
public class ColivingController {

    @Autowired
    private PropertyRepository propertyRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private ColivingResidentRepository residentRepository;
    @Autowired
    private ColivingFeeRecordRepository feeRecordRepository;
    @Autowired
    private ColivingEventRepository eventRepository;
    @Autowired
    private AmenityBookingRepository amenityBookingRepository;
    @Autowired
    private MaintenanceTicketRepository ticketRepository;
    @Autowired
    private EmailService emailService;

    // 1. SMART ROOMMATE MATCHING ALGORITHM
    @PostMapping("/match-rooms")
    public List<Map<String, Object>> matchRooms(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        int age = req.get("age") != null && !req.get("age").toString().isBlank()
                ? Integer.parseInt(req.get("age").toString())
                : 24;
        String sleep = req.getOrDefault("sleepSchedule", "EARLY_BIRD").toString();
        String diet = req.getOrDefault("dietPreference", "VEG").toString();
        String smoking = req.getOrDefault("smokingHabit", "NON_SMOKER").toString();
        String personality = req.getOrDefault("personality", "QUIET").toString();

        List<Room> vacantRooms = roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId)
                .stream().filter(r -> r.getOccupiedBeds() < r.getBedCapacity()).toList();

        List<Map<String, Object>> results = new ArrayList<>();
        for (Room room : vacantRooms) {
            List<ColivingResident> mates = residentRepository.findByRoomIdAndPropertyIdAndStatus(room.getId(),
                    propertyId, "ACTIVE");
            int score;
            String summary;

            if (mates.isEmpty()) {
                score = 85;
                summary = "Empty room available — fresh start!";
            } else {
                int totalScore = 0;
                List<String> mateNotes = new ArrayList<>();
                for (ColivingResident m : mates) {
                    int s = 0;
                    if (smoking.equals(m.getSmokingHabit()))
                        s += 30;
                    if (sleep.equals(m.getSleepSchedule()))
                        s += 25;
                    if (diet.equals(m.getDietPreference()))
                        s += 20;
                    if (personality.equals(m.getPersonality()))
                        s += 15;
                    if (Math.abs(age - m.getAge()) <= 5)
                        s += 10;
                    totalScore += s;
                    mateNotes.add(m.getFullName() + " (" + m.getAge() + "y, " + m.getProfession() + ")");
                }
                score = Math.round((float) totalScore / mates.size());
                summary = "Roommates: " + String.join(", ", mateNotes);
            }

            Map<String, Object> item = new HashMap<>();
            item.put("roomId", room.getId());
            item.put("roomNumber", room.getRoomNumber());
            item.put("sharingType", room.getSharingType());
            item.put("vacantBeds", room.getBedCapacity() - room.getOccupiedBeds());
            item.put("monthlyFee", room.getMonthlyFee());
            item.put("matchScore", score);
            item.put("summary", summary);
            results.add(item);
        }

        results.sort((a, b) -> Integer.compare((int) b.get("matchScore"), (int) a.get("matchScore")));
        return results;
    }

    // 2. CO-LIVING RESIDENTS CRUD
    @GetMapping("/residents")
    public List<Map<String, Object>> getResidents(@RequestParam Long propertyId) {
        List<ColivingResident> list = residentRepository.findByPropertyIdOrderByIdDesc(propertyId);
        List<Map<String, Object>> res = new ArrayList<>();
        for (ColivingResident r : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("colivingUniqueId", r.getColivingUniqueId());
            m.put("fullName", r.getFullName());
            m.put("email", r.getEmail());
            m.put("phone", r.getPhone());
            m.put("age", r.getAge());
            m.put("profession", r.getProfession());
            m.put("sleepSchedule", r.getSleepSchedule());
            m.put("dietPreference", r.getDietPreference());
            m.put("smokingHabit", r.getSmokingHabit());
            m.put("personality", r.getPersonality());
            m.put("roomNumber", r.getRoomNumber());
            m.put("monthlyFee", r.getMonthlyFee());
            m.put("securityDeposit", r.getSecurityDeposit());
            m.put("joinDate", r.getJoinDate());
            m.put("status", r.getStatus());
            m.put("accountActivated", r.isAccountActivated());
            res.add(m);
        }
        return res;
    }

    @PostMapping("/residents")
    public ResponseEntity<?> admitResident(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        Long roomId = Long.valueOf(req.get("roomId").toString());

        Room room = roomRepository.findByIdAndPropertyId(roomId, propertyId)
                .orElseThrow(() -> new RuntimeException("Room not found!"));

        if (room.getOccupiedBeds() >= room.getBedCapacity()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Room " + room.getRoomNumber() + " is full. No vacant beds available."));
        }

        long count = residentRepository.countByPropertyId(propertyId) + 1;
        String uniqueId;
        do {
            uniqueId = "CL-" + propertyId + "-" + (100 + count++);
        } while (residentRepository.findByColivingUniqueId(uniqueId).isPresent());

        ColivingResident r = new ColivingResident();
        r.setColivingUniqueId(uniqueId);
        r.setFullName(req.get("fullName").toString());
        r.setEmail(req.get("email").toString().trim().toLowerCase());
        r.setPhone(req.get("phone").toString());
        r.setAge(Integer.parseInt(req.get("age").toString()));
        r.setProfession(req.get("profession").toString());
        r.setSleepSchedule(req.get("sleepSchedule").toString());
        r.setDietPreference(req.get("dietPreference").toString());
        r.setSmokingHabit(req.get("smokingHabit").toString());
        r.setPersonality(req.get("personality").toString());
        r.setRoomId(room.getId());
        r.setRoomNumber(room.getRoomNumber());
        r.setMonthlyFee(req.get("monthlyFee") != null && !req.get("monthlyFee").toString().isBlank()
                ? Double.parseDouble(req.get("monthlyFee").toString())
                : room.getMonthlyFee());
        r.setSecurityDeposit(req.get("securityDeposit") != null && !req.get("securityDeposit").toString().isBlank()
                ? Double.parseDouble(req.get("securityDeposit").toString())
                : 0.0);
        r.setJoinDate(req.get("joinDate") != null && !req.get("joinDate").toString().isBlank()
                ? LocalDate.parse(req.get("joinDate").toString())
                : LocalDate.now());
        if (req.get("idProofName") != null)
            r.setIdProofName(req.get("idProofName").toString());
        if (req.get("idProofData") != null)
            r.setIdProofData(req.get("idProofData").toString());
        r.setStatus("ACTIVE");
        r.setPropertyId(propertyId);

        ColivingResident saved = residentRepository.save(r);
        room.setOccupiedBeds(room.getOccupiedBeds() + 1);
        roomRepository.save(room);

        return ResponseEntity.ok(Map.of(
                "message", "Co-Living Resident admitted successfully!",
                "colivingUniqueId", saved.getColivingUniqueId()));
    }

    @GetMapping("/residents/{id}/proof")
    public ResponseEntity<?> getResidentProof(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<ColivingResident> opt = residentRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty())
            return ResponseEntity.notFound().build();
        ColivingResident r = opt.get();
        return ResponseEntity.ok(Map.of(
                "fullName", r.getFullName(),
                "colivingUniqueId", r.getColivingUniqueId(),
                "idProofName", r.getIdProofName() != null ? r.getIdProofName() : "",
                "idProofData", r.getIdProofData() != null ? r.getIdProofData() : ""));
    }

    @PatchMapping("/residents/{id}/vacate")
    public ResponseEntity<?> vacateResident(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<ColivingResident> opt = residentRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty())
            return ResponseEntity.notFound().build();
        ColivingResident r = opt.get();
        if ("VACATED".equals(r.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Resident is already vacated."));
        }
        r.setStatus("VACATED");
        r.setLeaveDate(LocalDate.now());
        residentRepository.save(r);

        if (r.getRoomId() != null) {
            roomRepository.findById(r.getRoomId()).ifPresent(rm -> {
                rm.setOccupiedBeds(Math.max(0, rm.getOccupiedBeds() - 1));
                roomRepository.save(rm);
            });
        }
        return ResponseEntity.ok(Map.of("message", "Resident vacated and bed is now available."));
    }

    // 3. COMMUNITY EVENTS & RSVP
    @GetMapping("/events")
    public List<ColivingEvent> getEvents(@RequestParam Long propertyId) {
        return eventRepository.findByPropertyIdOrderByEventDateAsc(propertyId);
    }

    @PostMapping("/events")
    public ColivingEvent createEvent(@RequestBody ColivingEvent event) {
        return eventRepository.save(event);
    }

    @PostMapping("/events/{id}/rsvp")
    public ResponseEntity<?> rsvpEvent(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        String residentId = req.get("residentId").toString();
        String residentName = req.get("residentName").toString();

        Optional<ColivingEvent> opt = eventRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty())
            return ResponseEntity.notFound().build();

        ColivingEvent ev = opt.get();
        String token = "," + residentId + ",";
        String existingIds = ev.getRsvpResidentIds() != null ? ev.getRsvpResidentIds() : "";
        if (existingIds.contains(token)) {
            return ResponseEntity.badRequest().body(Map.of("error", "You have already joined this event!"));
        }

        ev.setRsvpResidentIds(existingIds.isEmpty() ? token : existingIds + residentId + ",");
        String names = ev.getRsvpNames() != null && !ev.getRsvpNames().isEmpty()
                ? ev.getRsvpNames() + ", " + residentName
                : residentName;
        ev.setRsvpNames(names);
        ev.setRsvpCount(ev.getRsvpCount() + 1);
        return ResponseEntity.ok(eventRepository.save(ev));
    }

    @DeleteMapping("/events/{id}")
    public ResponseEntity<?> deleteEvent(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<ColivingEvent> opt = eventRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty())
            return ResponseEntity.notFound().build();
        eventRepository.delete(opt.get());
        return ResponseEntity.ok(Map.of("message", "Event removed."));
    }

    // 4. AMENITIES SLOT BOOKING (Washing Machine, Iron Box, Kitchen, Game Room,
    // Gym)
    @GetMapping("/amenities")
    public List<AmenityBooking> getAmenityBookings(
            @RequestParam Long propertyId,
            @RequestParam(required = false) String date) {
        LocalDate d = (date != null && !date.isBlank()) ? LocalDate.parse(date) : LocalDate.now();
        return amenityBookingRepository.findByPropertyIdAndBookingDateOrderByIdDesc(propertyId, d);
    }

    @PostMapping("/amenities")
    public ResponseEntity<?> bookAmenity(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        String amenityName = req.get("amenityName").toString();
        LocalDate bookingDate = LocalDate.parse(req.get("bookingDate").toString());
        String timeSlot = req.get("timeSlot").toString();

        Optional<AmenityBooking> conflict = amenityBookingRepository
                .findByPropertyIdAndAmenityNameAndBookingDateAndTimeSlotAndStatus(propertyId, amenityName, bookingDate,
                        timeSlot, "BOOKED");

        if (conflict.isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", amenityName + " is already booked for " + timeSlot
                    + " on " + bookingDate + ". Please select another slot."));
        }

        AmenityBooking b = new AmenityBooking();
        b.setPropertyId(propertyId);
        b.setAmenityName(amenityName);
        b.setBookingDate(bookingDate);
        b.setTimeSlot(timeSlot);
        b.setResidentId(Long.valueOf(req.get("residentId").toString()));
        b.setResidentName(req.get("residentName").toString());
        b.setRoomNumber(req.get("roomNumber").toString());
        b.setStatus("BOOKED");
        return ResponseEntity.ok(amenityBookingRepository.save(b));
    }

    @PatchMapping("/amenities/{id}/cancel")
    public ResponseEntity<?> cancelAmenity(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<AmenityBooking> opt = amenityBookingRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty())
            return ResponseEntity.notFound().build();
        AmenityBooking b = opt.get();
        b.setStatus("CANCELLED");
        return ResponseEntity.ok(amenityBookingRepository.save(b));
    }

    // 5. MAINTENANCE REQUEST TICKETS (With Photo Upload!)
    @GetMapping("/tickets")
    public List<Map<String, Object>> getTickets(@RequestParam Long propertyId) {
        List<MaintenanceTicket> list = ticketRepository.findByPropertyIdOrderByCreatedAtDesc(propertyId);
        List<Map<String, Object>> res = new ArrayList<>();
        for (MaintenanceTicket t : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", t.getId());
            m.put("ticketNumber", t.getTicketNumber());
            m.put("residentId", t.getResidentId());
            m.put("residentName", t.getResidentName());
            m.put("roomNumber", t.getRoomNumber());
            m.put("category", t.getCategory());
            m.put("priority", t.getPriority());
            m.put("description", t.getDescription());
            m.put("status", t.getStatus());
            m.put("ownerRemark", t.getOwnerRemark());
            m.put("createdAt", t.getCreatedAt());
            m.put("hasPhoto", t.getPhotoData() != null && !t.getPhotoData().isEmpty());
            res.add(m);
        }
        return res;
    }

    @GetMapping("/tickets/{id}/photo")
    public ResponseEntity<?> getTicketPhoto(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<MaintenanceTicket> opt = ticketRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty())
            return ResponseEntity.notFound().build();
        MaintenanceTicket t = opt.get();
        return ResponseEntity.ok(Map.of(
                "ticketNumber", t.getTicketNumber(),
                "photoName", t.getPhotoName() != null ? t.getPhotoName() : "",
                "photoData", t.getPhotoData() != null ? t.getPhotoData() : ""));
    }

    @PostMapping("/tickets")
    public MaintenanceTicket createTicket(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        long count = ticketRepository.countByPropertyId(propertyId);

        MaintenanceTicket t = new MaintenanceTicket();
        t.setTicketNumber("TKT-" + (101 + count));
        t.setResidentId(Long.valueOf(req.get("residentId").toString()));
        t.setResidentName(req.get("residentName").toString());
        t.setRoomNumber(req.get("roomNumber").toString());
        t.setCategory(req.get("category").toString());
        t.setPriority(req.getOrDefault("priority", "MEDIUM").toString());
        t.setDescription(req.get("description").toString());
        if (req.get("photoName") != null)
            t.setPhotoName(req.get("photoName").toString());
        if (req.get("photoData") != null)
            t.setPhotoData(req.get("photoData").toString());
        t.setStatus("OPEN");
        t.setPropertyId(propertyId);
        return ticketRepository.save(t);
    }

    @PatchMapping("/tickets/{id}/status")
    public ResponseEntity<?> updateTicketStatus(@PathVariable Long id, @RequestBody Map<String, String> req) {
        Long propertyId = Long.valueOf(req.get("propertyId"));
        Optional<MaintenanceTicket> opt = ticketRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty())
            return ResponseEntity.notFound().build();
        MaintenanceTicket t = opt.get();
        t.setStatus(req.get("status"));
        if (req.get("ownerRemark") != null)
            t.setOwnerRemark(req.get("ownerRemark"));
        return ResponseEntity.ok(ticketRepository.save(t));
    }

    // 6. CO-LIVING FEES & ALERTS
    @GetMapping("/fees")
    public Map<String, Object> getFees(
            @RequestParam Long propertyId,
            @RequestParam(required = false, defaultValue = "0") int month,
            @RequestParam(required = false, defaultValue = "0") int year) {

        List<ColivingFeeRecord> records = (month > 0 && year > 0)
                ? feeRecordRepository.findByPropertyIdAndBillingMonthAndBillingYearOrderByIdDesc(propertyId, month,
                        year)
                : (year > 0 ? feeRecordRepository.findByPropertyIdAndBillingYearOrderByIdDesc(propertyId, year)
                        : feeRecordRepository.findByPropertyIdOrderByIdDesc(propertyId));

        int paidCount = 0, unpaidCount = 0;
        double collected = 0.0, pending = 0.0;
        for (ColivingFeeRecord f : records) {
            collected += f.getPaidAmount();
            if ("PAID".equals(f.getStatus()))
                paidCount++;
            else if ("PENDING".equals(f.getStatus()) || "PARTIAL".equals(f.getStatus())) {
                unpaidCount++;
                pending += f.getPendingAmount();
            }
        }
        return Map.of("records", records, "paidCount", paidCount, "unpaidCount", unpaidCount,
                "totalCollected", round2(collected), "totalPending", round2(pending));
    }

    @PostMapping("/fees/generate")
    @Transactional
    public ResponseEntity<?> generateFees(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        int month = Integer.parseInt(req.get("month").toString());
        int year = Integer.parseInt(req.get("year").toString());

        Property prop = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new RuntimeException("Property not found"));
        List<ColivingResident> active = residentRepository.findByPropertyIdOrderByIdDesc(propertyId)
                .stream().filter(r -> "ACTIVE".equals(r.getStatus())).toList();

        String monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + year;
        int dueDay = Math.min(Math.max(prop.getDueDayOfMonth(), 1), 28);
        LocalDate dueDate = LocalDate.of(year, month, dueDay);
        int generated = 0;
        long seq = feeRecordRepository.countByPropertyId(propertyId);

        for (ColivingResident r : active) {
            if (feeRecordRepository.findByResidentIdAndBillingMonthAndBillingYear(r.getId(), month, year).isPresent())
                continue;

            List<ColivingFeeRecord> history = feeRecordRepository
                    .findByResidentIdOrderByBillingYearDescBillingMonthDesc(r.getId());
            double prevDue = 0.0;
            for (ColivingFeeRecord old : history) {
                boolean isEarlier = (old.getBillingYear() < year)
                        || (old.getBillingYear() == year && old.getBillingMonth() < month);
                if (isEarlier && old.getPendingAmount() > 0) {
                    prevDue += old.getPendingAmount();
                    old.setPendingAmount(0.0);
                    old.setStatus("CARRIED_FORWARD");
                    feeRecordRepository.save(old);
                }
            }

            double total = round2(r.getMonthlyFee() + prevDue);
            ColivingFeeRecord bill = new ColivingFeeRecord();
            bill.setBillNumber("CLF-" + (1001 + seq++));
            bill.setResidentId(r.getId());
            bill.setColivingUniqueId(r.getColivingUniqueId());
            bill.setResidentName(r.getFullName());
            bill.setRoomNumber(r.getRoomNumber());
            bill.setBillingMonth(month);
            bill.setBillingYear(year);
            bill.setMonthLabel(monthName);
            bill.setCurrentMonthFee(round2(r.getMonthlyFee()));
            bill.setPreviousDue(round2(prevDue));
            bill.setTotalPayable(total);
            bill.setPaidAmount(0.0);
            bill.setPendingAmount(total);
            bill.setStatus("PENDING");
            bill.setPaymentMode("NONE");
            bill.setDueDate(dueDate);
            bill.setPropertyId(propertyId);
            feeRecordRepository.save(bill);
            generated++;
        }
        return ResponseEntity
                .ok(Map.of("message", generated + " Co-Living monthly bills generated for " + monthName + "!"));
    }

    @PostMapping("/fees/{id}/pay")
    @Transactional
    public ResponseEntity<?> payFee(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        double amount = Double.parseDouble(req.get("amount").toString());
        String mode = req.get("paymentMode").toString();

        ColivingFeeRecord bill = feeRecordRepository.findByIdAndPropertyId(id, propertyId)
                .orElseThrow(() -> new RuntimeException("Fee record not found!"));
        if (amount <= 0)
            return ResponseEntity.badRequest().body(Map.of("error", "Payment amount must be greater than zero."));

        double newPaid = round2(bill.getPaidAmount() + amount);
        double newPending = round2(Math.max(0.0, bill.getTotalPayable() - newPaid));
        bill.setPaidAmount(newPaid);
        bill.setPendingAmount(newPending);
        bill.setPaymentMode(mode);
        bill.setPaidDate(LocalDate.now());
        bill.setStatus(newPending <= 0.0 ? "PAID" : "PARTIAL");
        return ResponseEntity.ok(feeRecordRepository.save(bill));
    }

    @PostMapping("/fees/{id}/alert")
    public ResponseEntity<?> sendAlert(@PathVariable Long id, @RequestParam Long propertyId) {
        ColivingFeeRecord bill = feeRecordRepository.findByIdAndPropertyId(id, propertyId)
                .orElseThrow(() -> new RuntimeException("Fee record not found!"));
        ColivingResident r = residentRepository.findByIdAndPropertyId(bill.getResidentId(), propertyId)
                .orElseThrow(() -> new RuntimeException("Resident not found!"));
        Property prop = propertyRepository.findById(propertyId).orElse(null);
        String name = prop != null ? prop.getPropertyName() : "StayFlow Co-Living";

        String subject = "⚠️ Co-Living Rent Reminder (" + bill.getMonthLabel() + ") - " + name;
        String msg = "Dear " + r.getFullName() + " (ID: " + r.getColivingUniqueId() + ", Room: " + r.getRoomNumber()
                + "),\n\n"
                + "Your Co-Living rent for " + bill.getMonthLabel() + " at " + name + " is pending.\n\n"
                + "• Current Month Fee: Rs." + bill.getCurrentMonthFee() + "\n"
                + "• Previous Unpaid Due: Rs." + bill.getPreviousDue() + "\n"
                + "• Already Paid: Rs." + bill.getPaidAmount() + "\n"
                + "• TOTAL PENDING DUE: Rs." + bill.getPendingAmount() + "\n"
                + "• Due Date: " + bill.getDueDate()
                + "\n\nPlease complete payment via your StayFlow Resident Portal.\nRegards,\n" + name;

        boolean emailed = emailService.sendEmail(r.getEmail(), subject, msg);
        return ResponseEntity.ok(Map.of("alertText", msg, "residentPhone", r.getPhone(), "residentEmail", r.getEmail(),
                "emailed", emailed));
    }

    // 7. OWNER & RESIDENT DASHBOARDS
    @GetMapping("/owner-dashboard/{propertyId}")
    public Map<String, Object> getOwnerDashboard(
            @PathVariable Long propertyId,
            @RequestParam(required = false, defaultValue = "0") int month,
            @RequestParam(required = false, defaultValue = "0") int year) {

        List<Room> rooms = roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
        int totalBeds = rooms.stream().mapToInt(Room::getBedCapacity).sum();
        int occupiedBeds = rooms.stream().mapToInt(Room::getOccupiedBeds).sum();

        Map<String, Object> feeStats = getFees(propertyId, month, year);
        List<MaintenanceTicket> tickets = ticketRepository.findByPropertyIdOrderByCreatedAtDesc(propertyId);
        long openTickets = tickets.stream().filter(t -> !"RESOLVED".equals(t.getStatus())).count();
        int eventsCount = eventRepository.findByPropertyIdOrderByEventDateAsc(propertyId).size();
        long todayBookings = amenityBookingRepository
                .findByPropertyIdAndBookingDateOrderByIdDesc(propertyId, LocalDate.now())
                .stream().filter(b -> "BOOKED".equals(b.getStatus())).count();

        Map<String, Object> res = new HashMap<>();
        res.put("totalRooms", rooms.size());
        res.put("totalBeds", totalBeds);
        res.put("occupiedBeds", occupiedBeds);
        res.put("vacantBeds", Math.max(0, totalBeds - occupiedBeds));
        res.put("paidCount", feeStats.get("paidCount"));
        res.put("unpaidCount", feeStats.get("unpaidCount"));
        res.put("totalCollected", feeStats.get("totalCollected"));
        res.put("totalPending", feeStats.get("totalPending"));
        res.put("openTickets", openTickets);
        res.put("eventsCount", eventsCount);
        res.put("todayBookings", todayBookings);
        res.put("recentTickets", tickets.size() > 5 ? tickets.subList(0, 5) : tickets);
        return res;
    }

    @GetMapping("/resident-dashboard/{residentId}")
    public ResponseEntity<?> getResidentDashboard(@PathVariable Long residentId) {
        Optional<ColivingResident> opt = residentRepository.findById(residentId);
        if (opt.isEmpty())
            return ResponseEntity.notFound().build();

        ColivingResident me = opt.get();
        Property prop = propertyRepository.findById(me.getPropertyId()).orElse(null);
        Room room = me.getRoomId() != null ? roomRepository.findById(me.getRoomId()).orElse(null) : null;

        List<Map<String, Object>> roommates = new ArrayList<>();
        if (me.getRoomId() != null) {
            for (ColivingResident m : residentRepository.findByRoomIdAndPropertyIdAndStatus(me.getRoomId(),
                    me.getPropertyId(), "ACTIVE")) {
                if (!m.getId().equals(me.getId())) {
                    int score = 0;
                    if (me.getSmokingHabit().equals(m.getSmokingHabit()))
                        score += 30;
                    if (me.getSleepSchedule().equals(m.getSleepSchedule()))
                        score += 25;
                    if (me.getDietPreference().equals(m.getDietPreference()))
                        score += 20;
                    if (me.getPersonality().equals(m.getPersonality()))
                        score += 15;
                    if (Math.abs(me.getAge() - m.getAge()) <= 5)
                        score += 10;

                    roommates.add(Map.of(
                            "fullName", m.getFullName(),
                            "phone", m.getPhone(),
                            "age", m.getAge(),
                            "profession", m.getProfession(),
                            "habits", m.getSleepSchedule() + " • " + m.getDietPreference() + " • " + m.getPersonality(),
                            "matchScore", score));
                }
            }
        }

        List<ColivingFeeRecord> fees = feeRecordRepository
                .findByResidentIdOrderByBillingYearDescBillingMonthDesc(me.getId());
        double pending = 0.0, paid = 0.0;
        boolean redAlert = false;
        String redAlertMsg = "";
        LocalDate today = LocalDate.now();
        for (ColivingFeeRecord f : fees) {
            paid += f.getPaidAmount();
            if ("PENDING".equals(f.getStatus()) || "PARTIAL".equals(f.getStatus())) {
                pending += f.getPendingAmount();
                if (f.getDueDate() != null && !today.isBefore(f.getDueDate().minusDays(4))) {
                    redAlert = true;
                    redAlertMsg = "🚨 RENT DUE ALERT: Rs." + f.getPendingAmount() + " for " + f.getMonthLabel()
                            + " is due by " + f.getDueDate() + "!";
                }
            }
        }

        List<ColivingEvent> events = eventRepository.findByPropertyIdOrderByEventDateAsc(me.getPropertyId());
        List<AmenityBooking> myBookings = amenityBookingRepository.findByResidentIdOrderByBookingDateDesc(me.getId());
        List<MaintenanceTicket> myTickets = ticketRepository.findByResidentIdOrderByCreatedAtDesc(me.getId());

        Map<String, Object> res = new HashMap<>();
        res.put("resident", Map.ofEntries(
                Map.entry("id", me.getId()),
                Map.entry("colivingUniqueId", me.getColivingUniqueId()),
                Map.entry("fullName", me.getFullName()),
                Map.entry("age", me.getAge()),
                Map.entry("profession", me.getProfession()),
                Map.entry("sleepSchedule", me.getSleepSchedule()),
                Map.entry("dietPreference", me.getDietPreference()),
                Map.entry("smokingHabit", me.getSmokingHabit()),
                Map.entry("personality", me.getPersonality()),
                Map.entry("roomNumber", me.getRoomNumber()),
                Map.entry("monthlyFee", me.getMonthlyFee()),
                Map.entry("securityDeposit", me.getSecurityDeposit()),
                Map.entry("joinDate", me.getJoinDate())));
        res.put("property", prop);
        res.put("room", room);
        res.put("roommates", roommates);
        res.put("fees", fees);
        res.put("events", events);
        res.put("myBookings", myBookings);
        res.put("myTickets", myTickets);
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