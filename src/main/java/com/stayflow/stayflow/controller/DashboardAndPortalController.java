package com.stayflow.stayflow.controller;

import com.stayflow.stayflow.entity.*;
import com.stayflow.stayflow.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/portal")
@CrossOrigin("*")
public class DashboardAndPortalController {

    @Autowired private PropertyRepository propertyRepository;
    @Autowired private FloorRepository floorRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private HotelRoomRepository hotelRoomRepository;
    @Autowired private HostelerRepository hostelerRepository;
    @Autowired private FeeRecordRepository feeRecordRepository;
    @Autowired private PgFeeRecordRepository pgFeeRecordRepository;
    @Autowired private PgVisitorRepository pgVisitorRepository;
    @Autowired private ColivingFeeRecordRepository colivingFeeRecordRepository;
    @Autowired private MaintenanceTicketRepository ticketRepository;
    @Autowired private HotelBookingRepository hotelBookingRepository;
    @Autowired private RoomServiceOrderRepository orderRepository;
    @Autowired private WorkerRepository workerRepository;
    @Autowired private WorkerAttendanceRepository attendanceRepository;
    @Autowired private MessMenuRepository messMenuRepository;
    @Autowired private FoodReviewRepository foodReviewRepository;

    @GetMapping("/explore")
    public List<Map<String, Object>> exploreProperties(
            @RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(required = false, defaultValue = "ALL") String type) {

        String q = query.trim().toLowerCase();
        String t = type.trim().toUpperCase();
        List<Property> allProps = propertyRepository.findAll();
        List<Map<String, Object>> results = new ArrayList<>();

        for (Property p : allProps) {
            if (!"ALL".equals(t) && !t.equals(p.getPropertyType())) continue;

            String city = p.getCity() != null ? p.getCity() : "";
            String area = p.getArea() != null ? p.getArea() : "";
            String addr = p.getAddress() != null ? p.getAddress() : "";
            String searchable = (p.getPropertyName() + " " + city + " " + area + " " + addr).toLowerCase();

            if (!q.isEmpty() && !searchable.contains(q)) continue;

            long availableUnits;
            String unitLabel;
            double startingPrice;

            if ("HOTEL".equals(p.getPropertyType())) {
                List<HotelRoom> hRooms = hotelRoomRepository.findByPropertyIdOrderByRoomNumberAsc(p.getId());
                availableUnits = hRooms.stream().filter(r -> "CLEAN".equals(r.getHousekeepingStatus())).count();
                unitLabel = "Clean Room(s)";
                startingPrice = hRooms.stream().mapToDouble(HotelRoom::getWeekdayPrice).min().orElse(0.0);
            } else {
                List<Room> rList = roomRepository.findByPropertyIdOrderByRoomNumberAsc(p.getId());
                availableUnits = rList.stream().mapToLong(r -> Math.max(0, r.getBedCapacity() - r.getOccupiedBeds())).sum();
                unitLabel = "Vacant Bed(s)";
                startingPrice = rList.stream().mapToDouble(Room::getMonthlyFee).min().orElse(0.0);
            }

            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getId());
            item.put("propertyName", p.getPropertyName());
            item.put("propertyType", p.getPropertyType());
            item.put("ownerName", p.getOwnerName());
            item.put("phone", p.getPhone());
            item.put("city", city);
            item.put("area", area);
            item.put("address", addr);
            item.put("latitude", p.getLatitude());
            item.put("longitude", p.getLongitude());
            item.put("availableUnits", availableUnits);
            item.put("unitLabel", unitLabel);
            item.put("startingPrice", startingPrice);
            results.add(item);
        }
        return results;
    }

    @GetMapping("/owner-dashboard/{propertyId}")
    public Map<String, Object> getOwnerDashboard(
            @PathVariable Long propertyId,
            @RequestParam(required = false, defaultValue = "0") int month,
            @RequestParam(required = false, defaultValue = "0") int year) {

        List<Floor> floors = floorRepository.findByPropertyIdOrderByIdAsc(propertyId);
        List<Room> rooms = roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
        List<Hosteler> activeHostelers = hostelerRepository.findByPropertyIdOrderByIdDesc(propertyId)
                .stream().filter(h -> "ACTIVE".equals(h.getStatus())).toList();

        int totalBeds = 0, occupiedBeds = 0;
        int totalFans = 0, workingFans = 0, totalRoomLights = 0, workingRoomLights = 0;
        int totalFloorLights = 0, workingFloorLights = 0, totalCameras = 0, workingCameras = 0;
        List<String> infraIssues = new ArrayList<>();

        for (Floor f : floors) {
            totalFloorLights += f.getTotalFloorLights();
            workingFloorLights += f.getWorkingFloorLights();
            totalCameras += f.getTotalCameras();
            workingCameras += f.getWorkingCameras();
            if (f.getWorkingFloorLights() < f.getTotalFloorLights()) {
                infraIssues.add(f.getFloorName() + ": " + (f.getTotalFloorLights() - f.getWorkingFloorLights()) + " Floor Light(s) not working");
            }
            if (f.getWorkingCameras() < f.getTotalCameras()) {
                infraIssues.add(f.getFloorName() + ": " + (f.getTotalCameras() - f.getWorkingCameras()) + " CCTV Camera(s) offline");
            }
        }

        for (Room r : rooms) {
            totalBeds += r.getBedCapacity();
            occupiedBeds += r.getOccupiedBeds();
            totalFans += r.getTotalFans();
            workingFans += r.getWorkingFans();
            totalRoomLights += r.getTotalLights();
            workingRoomLights += r.getWorkingLights();
            if (r.getWorkingFans() < r.getTotalFans()) {
                infraIssues.add("Room " + r.getRoomNumber() + ": " + (r.getTotalFans() - r.getWorkingFans()) + " Fan(s) faulty");
            }
            if (r.getWorkingLights() < r.getTotalLights()) {
                infraIssues.add("Room " + r.getRoomNumber() + ": " + (r.getTotalLights() - r.getWorkingLights()) + " Light(s) faulty");
            }
        }

        List<FeeRecord> fees;
        if (month > 0 && year > 0) {
            fees = feeRecordRepository.findByPropertyIdAndBillingMonthAndBillingYearOrderByIdDesc(propertyId, month, year);
        } else if (year > 0) {
            fees = feeRecordRepository.findByPropertyIdAndBillingYearOrderByIdDesc(propertyId, year);
        } else {
            fees = feeRecordRepository.findByPropertyIdOrderByIdDesc(propertyId);
        }

        int paidCount = 0, unpaidCount = 0;
        double totalCollected = 0.0, totalPending = 0.0;
        for (FeeRecord f : fees) {
            totalCollected += f.getPaidAmount();
            if ("PAID".equals(f.getStatus())) paidCount++;
            else if ("PENDING".equals(f.getStatus()) || "PARTIAL".equals(f.getStatus())) {
                unpaidCount++;
                totalPending += f.getPendingAmount();
            }
        }

        int totalWorkers = workerRepository.findByPropertyIdOrderByIdDesc(propertyId).size();
        long presentWorkers = attendanceRepository.findByPropertyIdAndAttendanceDateOrderByIdDesc(propertyId, LocalDate.now())
                .stream().filter(a -> "PRESENT".equals(a.getStatus())).count();

        List<FoodReview> reviews = foodReviewRepository.findByPropertyIdOrderByCreatedAtDesc(propertyId);
        double avgFoodRating = reviews.stream().mapToInt(FoodReview::getRating).average().orElse(0.0);

        Map<String, Object> res = new HashMap<>();
        res.put("totalFloors", floors.size());
        res.put("totalRooms", rooms.size());
        res.put("totalBeds", totalBeds);
        res.put("occupiedBeds", occupiedBeds);
        res.put("vacantBeds", Math.max(0, totalBeds - occupiedBeds));
        res.put("activeHostelersCount", activeHostelers.size());

        res.put("totalFans", totalFans);
        res.put("workingFans", workingFans);
        res.put("totalRoomLights", totalRoomLights);
        res.put("workingRoomLights", workingRoomLights);
        res.put("totalFloorLights", totalFloorLights);
        res.put("workingFloorLights", workingFloorLights);
        res.put("totalCameras", totalCameras);
        res.put("workingCameras", workingCameras);
        res.put("infraIssues", infraIssues);

        res.put("paidCount", paidCount);
        res.put("unpaidCount", unpaidCount);
        res.put("totalCollected", Math.round(totalCollected * 100.0) / 100.0);
        res.put("totalPending", Math.round(totalPending * 100.0) / 100.0);

        res.put("totalWorkers", totalWorkers);
        res.put("presentWorkers", presentWorkers);
        res.put("avgFoodRating", Math.round(avgFoodRating * 10.0) / 10.0);
        res.put("recentReviews", reviews.size() > 6 ? reviews.subList(0, 6) : reviews);
        res.put("rooms", rooms);

        return res;
    }

    @GetMapping("/hosteler-dashboard/{hostelerId}")
    public ResponseEntity<?> getHostelerDashboard(@PathVariable Long hostelerId) {
        Optional<Hosteler> opt = hostelerRepository.findById(hostelerId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Hosteler me = opt.get();
        Property prop = propertyRepository.findById(me.getPropertyId()).orElse(null);
        Room room = me.getRoomId() != null ? roomRepository.findById(me.getRoomId()).orElse(null) : null;

        List<Map<String, String>> roommates = new ArrayList<>();
        if (me.getRoomId() != null) {
            List<Hosteler> roomList = hostelerRepository.findByRoomIdAndPropertyIdAndStatus(me.getRoomId(), me.getPropertyId(), "ACTIVE");
            for (Hosteler mate : roomList) {
                if (!mate.getId().equals(me.getId())) {
                    roommates.add(Map.of(
                            "fullName", mate.getFullName(),
                            "phone", mate.getPhone(),
                            "hostelUniqueId", mate.getHostelUniqueId()
                    ));
                }
            }
        }

        MessMenu todayMenu = messMenuRepository.findByPropertyIdAndMenuDate(me.getPropertyId(), LocalDate.now())
                .orElseGet(() -> {
                    List<MessMenu> all = messMenuRepository.findByPropertyIdOrderByMenuDateDesc(me.getPropertyId());
                    return all.isEmpty() ? null : all.get(0);
                });

        List<FeeRecord> myFees = feeRecordRepository.findByHostelerIdOrderByBillingYearDescBillingMonthDesc(me.getId());
        double totalPending = 0.0;
        double totalPaid = 0.0;
        boolean redAlert = false;
        String redAlertMsg = "";

        LocalDate today = LocalDate.now();
        for (FeeRecord f : myFees) {
            totalPaid += f.getPaidAmount();
            if ("PENDING".equals(f.getStatus()) || "PARTIAL".equals(f.getStatus())) {
                totalPending += f.getPendingAmount();
                if (f.getDueDate() != null && !today.isBefore(f.getDueDate().minusDays(4))) {
                    redAlert = true;
                    redAlertMsg = "🚨 FEE DUE ALERT: Rs." + f.getPendingAmount() + " for " + f.getMonthLabel()
                            + " is due by " + f.getDueDate() + "! (Current: Rs." + f.getCurrentMonthFee()
                            + " + Previous Due: Rs." + f.getPreviousDue() + ")";
                }
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("hosteler", Map.of(
                "id", me.getId(),
                "hostelUniqueId", me.getHostelUniqueId(),
                "fullName", me.getFullName(),
                "email", me.getEmail(),
                "phone", me.getPhone(),
                "roomNumber", me.getRoomNumber(),
                "monthlyFee", me.getMonthlyFee(),
                "joinDate", me.getJoinDate(),
                "parentName", me.getParentName() != null ? me.getParentName() : "",
                "parentPhone", me.getParentPhone() != null ? me.getParentPhone() : ""
        ));
        res.put("property", prop);
        res.put("room", room);
        res.put("roommates", roommates);
        res.put("todayMenu", todayMenu);
        res.put("fees", myFees);
        res.put("totalPending", Math.round(totalPending * 100.0) / 100.0);
        res.put("totalPaid", Math.round(totalPaid * 100.0) / 100.0);
        res.put("redAlert", redAlert);
        res.put("redAlertMsg", redAlertMsg);

        return ResponseEntity.ok(res);
    }

    @GetMapping("/property/{propertyId}")
    public ResponseEntity<?> getProperty(@PathVariable Long propertyId) {
        return propertyRepository.findById(propertyId).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/property/{propertyId}")
    public ResponseEntity<?> updateProperty(@PathVariable Long propertyId, @RequestBody Map<String, Object> req) {
        Optional<Property> opt = propertyRepository.findById(propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        Property p = opt.get();
        if (req.get("propertyName") != null) p.setPropertyName(req.get("propertyName").toString());
        if (req.get("phone") != null) p.setPhone(req.get("phone").toString());
        if (req.get("address") != null) p.setAddress(req.get("address").toString());
        if (req.get("upiId") != null) p.setUpiId(req.get("upiId").toString());
        if (req.get("dueDayOfMonth") != null) p.setDueDayOfMonth(Integer.parseInt(req.get("dueDayOfMonth").toString()));
        if (req.get("city") != null) p.setCity(req.get("city").toString());
        if (req.get("area") != null) p.setArea(req.get("area").toString());
        if (req.get("latitude") != null && !req.get("latitude").toString().isBlank()) {
            p.setLatitude(Double.parseDouble(req.get("latitude").toString()));
        }
        if (req.get("longitude") != null && !req.get("longitude").toString().isBlank()) {
            p.setLongitude(Double.parseDouble(req.get("longitude").toString()));
        }
        return ResponseEntity.ok(propertyRepository.save(p));
    }

    // SMART 4-VERTICAL CHATBOT
    @GetMapping("/chatbot")
    public Map<String, String> chatbotQuery(
            @RequestParam Long propertyId,
            @RequestParam String query) {

        Property prop = propertyRepository.findById(propertyId).orElse(null);
        String type = prop != null ? prop.getPropertyType() : "HOSTEL";
        String q = query.toLowerCase();

        if (q.contains("bed") || q.contains("vacant") || q.contains("room") || q.contains("clean") || q.contains("housekeeping")) {
            if ("HOTEL".equals(type)) {
                List<HotelRoom> hRooms = hotelRoomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
                long clean = hRooms.stream().filter(r -> "CLEAN".equals(r.getHousekeepingStatus())).count();
                long occ = hRooms.stream().filter(r -> "OCCUPIED".equals(r.getHousekeepingStatus())).count();
                long dirty = hRooms.stream().filter(r -> "DIRTY".equals(r.getHousekeepingStatus())).count();
                return Map.of("reply", "🛎️ Hotel Rooms: " + hRooms.size() + " | 🟢 Clean: " + clean + " | 🔴 Occupied: " + occ + " | 🟡 Needs Cleaning: " + dirty);
            }
            List<Room> rooms = roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
            int total = rooms.stream().mapToInt(Room::getBedCapacity).sum();
            int occ = rooms.stream().mapToInt(Room::getOccupiedBeds).sum();
            return Map.of("reply", "🏠 Total Rooms: " + rooms.size() + " | Total Beds: " + total + " | Occupied: " + occ + " | Vacant Beds: " + Math.max(0, total - occ));
        }

        if (q.contains("fee") || q.contains("pending") || q.contains("due") || q.contains("rent") || q.contains("bill")) {
            double pending = switch (type) {
                case "PG" -> pgFeeRecordRepository.findByPropertyIdOrderByIdDesc(propertyId).stream()
                        .filter(f -> !"PAID".equals(f.getStatus()) && !"CARRIED_FORWARD".equals(f.getStatus()))
                        .mapToDouble(PgFeeRecord::getPendingAmount).sum();
                case "COLIVING" -> colivingFeeRecordRepository.findByPropertyIdOrderByIdDesc(propertyId).stream()
                        .filter(f -> !"PAID".equals(f.getStatus()) && !"CARRIED_FORWARD".equals(f.getStatus()))
                        .mapToDouble(ColivingFeeRecord::getPendingAmount).sum();
                case "HOTEL" -> hotelBookingRepository.findByPropertyIdOrderByIdDesc(propertyId).stream()
                        .mapToDouble(HotelBooking::getPendingAmount).sum();
                default -> feeRecordRepository.findByPropertyIdOrderByIdDesc(propertyId).stream()
                        .filter(f -> !"PAID".equals(f.getStatus()) && !"CARRIED_FORWARD".equals(f.getStatus()))
                        .mapToDouble(FeeRecord::getPendingAmount).sum();
            };
            return Map.of("reply", "💰 Total Pending " + type + " Dues right now: Rs." + Math.round(pending * 100.0) / 100.0);
        }

        if (q.contains("food") || q.contains("mess") || q.contains("menu") || q.contains("order")) {
            if ("HOTEL".equals(type)) {
                long preparing = orderRepository.findByPropertyIdOrderByOrderedAtDesc(propertyId).stream()
                        .filter(o -> "PREPARING".equals(o.getOrderStatus())).count();
                return Map.of("reply", "🍽️ Active Room Service Orders Preparing: " + preparing + ". Check 'Menu & Room Service' to manage orders.");
            }
            Optional<MessMenu> menu = messMenuRepository.findByPropertyIdAndMenuDate(propertyId, LocalDate.now());
            if (menu.isPresent()) {
                MessMenu m = menu.get();
                return Map.of("reply", "🍽️ Today's Mess Menu:\nBreakfast: " + m.getBreakfast() + "\nLunch: " + m.getLunch() + "\nSnacks: " + m.getSnacks() + "\nDinner: " + m.getDinner());
            }
            return Map.of("reply", "🍽️ Today's mess menu has not been updated yet.");
        }

        if (q.contains("visitor")) {
            long inside = pgVisitorRepository.findByPropertyIdOrderByEntryTimeDesc(propertyId).stream()
                    .filter(v -> "INSIDE".equals(v.getStatus())).count();
            return Map.of("reply", "🪪 Visitors currently inside the PG: " + inside);
        }

        if (q.contains("ticket") || q.contains("maintenance")) {
            long open = ticketRepository.findByPropertyIdOrderByCreatedAtDesc(propertyId).stream()
                    .filter(t -> !"RESOLVED".equals(t.getStatus())).count();
            return Map.of("reply", "🛠️ Open Maintenance Tickets: " + open);
        }

        if (q.contains("fan") || q.contains("light") || q.contains("camera") || q.contains("infra")) {
            List<Room> rooms = roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
            int faultyFans = rooms.stream().mapToInt(r -> Math.max(0, r.getTotalFans() - r.getWorkingFans())).sum();
            int faultyLights = rooms.stream().mapToInt(r -> Math.max(0, r.getTotalLights() - r.getWorkingLights())).sum();
            return Map.of("reply", "🛠️ Room Infrastructure Status: " + faultyFans + " Faulty Fan(s), " + faultyLights + " Faulty Room Light(s).");
        }

        return Map.of("reply", "🤖 Hi! I am StayFlow " + type + " Assistant. Ask me about 'vacant rooms', 'pending dues', 'today menu', 'visitors', 'tickets', or 'infra status'!");
    }
}