package com.stayflow.stayflow.controller;

import com.stayflow.stayflow.entity.*;
import com.stayflow.stayflow.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/api/hotel")
@CrossOrigin("*")
public class HotelController {

    @Autowired private PropertyRepository propertyRepository;
    @Autowired private HotelRoomRepository roomRepository;
    @Autowired private HotelBookingRepository bookingRepository;
    @Autowired private HotelFoodMenuRepository menuRepository;
    @Autowired private RoomServiceOrderRepository orderRepository;

    // 1. HOTEL ROOMS & LIVE HOUSEKEEPING (GREEN = CLEAN, RED = OCCUPIED, YELLOW = DIRTY)
    @GetMapping("/rooms")
    public List<HotelRoom> getRooms(@RequestParam Long propertyId) {
        return roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
    }

    @PostMapping("/rooms")
    public HotelRoom addRoom(@RequestBody HotelRoom room) {
        if (room.getHousekeepingStatus() == null || room.getHousekeepingStatus().isBlank()) {
            room.setHousekeepingStatus("CLEAN");
        }
        return roomRepository.save(room);
    }

    @PutMapping("/rooms/{id}")
    public ResponseEntity<?> updateRoom(@PathVariable Long id, @RequestBody HotelRoom updated) {
        Optional<HotelRoom> opt = roomRepository.findByIdAndPropertyId(id, updated.getPropertyId());
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        HotelRoom r = opt.get();
        r.setRoomNumber(updated.getRoomNumber());
        r.setFloorName(updated.getFloorName());
        r.setRoomType(updated.getRoomType());
        r.setMaxGuests(updated.getMaxGuests());
        r.setWeekdayPrice(updated.getWeekdayPrice());
        r.setWeekendPrice(updated.getWeekendPrice());
        r.setExtraPersonCharge(updated.getExtraPersonCharge());
        r.setAmenities(updated.getAmenities());
        if (updated.getPhotoData() != null && !updated.getPhotoData().isEmpty()) {
            r.setPhotoName(updated.getPhotoName());
            r.setPhotoData(updated.getPhotoData());
        }
        return ResponseEntity.ok(roomRepository.save(r));
    }

    @PatchMapping("/rooms/{id}/housekeeping")
    public ResponseEntity<?> updateHousekeeping(
            @PathVariable Long id,
            @RequestParam Long propertyId,
            @RequestParam String status) {
        Optional<HotelRoom> opt = roomRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        HotelRoom r = opt.get();
        r.setHousekeepingStatus(status.toUpperCase());
        return ResponseEntity.ok(roomRepository.save(r));
    }

    @DeleteMapping("/rooms/{id}")
    public ResponseEntity<?> deleteRoom(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<HotelRoom> opt = roomRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        roomRepository.delete(opt.get());
        return ResponseEntity.ok(Map.of("message", "Room deleted successfully."));
    }

    // 2. DATE-BASED AVAILABILITY & DYNAMIC WEEKDAY/WEEKEND PRICING
    @GetMapping("/available-rooms")
    public ResponseEntity<?> searchAvailableRooms(
            @RequestParam Long propertyId,
            @RequestParam String checkIn,
            @RequestParam String checkOut) {

        LocalDate inDate = LocalDate.parse(checkIn);
        LocalDate outDate = LocalDate.parse(checkOut);
        if (!outDate.isAfter(inDate)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Check-out date must be after check-in date."));
        }

        List<HotelRoom> allRooms = roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
        List<HotelBooking> activeBookings = bookingRepository.findByPropertyIdAndBookingStatusIn(
                propertyId, List.of("BOOKED", "CHECKED_IN"));

        List<Map<String, Object>> availableList = new ArrayList<>();

        for (HotelRoom room : allRooms) {
            boolean isBooked = activeBookings.stream().anyMatch(b ->
                    b.getRoomId().equals(room.getId()) &&
                    b.getCheckInDate().isBefore(outDate) &&
                    b.getCheckOutDate().isAfter(inDate)
            );
            if (isBooked) continue;

            Map<String, Object> pricing = calculateDynamicRent(room, inDate, outDate);
            Map<String, Object> item = new HashMap<>();
            item.put("room", room);
            item.putAll(pricing);
            availableList.add(item);
        }

        return ResponseEntity.ok(availableList);
    }

    private Map<String, Object> calculateDynamicRent(HotelRoom room, LocalDate inDate, LocalDate outDate) {
        long totalNights = ChronoUnit.DAYS.between(inDate, outDate);
        int weekdayNights = 0;
        int weekendNights = 0;
        double rentSum = 0.0;

        LocalDate cur = inDate;
        while (cur.isBefore(outDate)) {
            DayOfWeek dow = cur.getDayOfWeek();
            boolean isWeekend = (dow == DayOfWeek.FRIDAY || dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY);
            if (isWeekend) {
                weekendNights++;
                rentSum += room.getWeekendPrice();
            } else {
                weekdayNights++;
                rentSum += room.getWeekdayPrice();
            }
            cur = cur.plusDays(1);
        }
        return Map.of(
                "totalNights", totalNights,
                "weekdayNights", weekdayNights,
                "weekendNights", weekendNights,
                "calculatedRent", round2(rentSum)
        );
    }

    // 3. BOOKINGS, CHECK-IN, CHECK-OUT & CONSOLIDATED BILLING
    @GetMapping("/bookings")
    public List<Map<String, Object>> getBookings(@RequestParam Long propertyId) {
        List<HotelBooking> list = bookingRepository.findByPropertyIdOrderByIdDesc(propertyId);
        List<Map<String, Object>> res = new ArrayList<>();
        for (HotelBooking b : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", b.getId());
            m.put("bookingUniqueId", b.getBookingUniqueId());
            m.put("roomId", b.getRoomId());
            m.put("roomNumber", b.getRoomNumber());
            m.put("roomType", b.getRoomType());
            m.put("guestName", b.getGuestName());
            m.put("guestEmail", b.getGuestEmail());
            m.put("guestPhone", b.getGuestPhone());
            m.put("extraPersons", b.getExtraPersons());
            m.put("extraPersonCost", b.getExtraPersonCost());
            m.put("checkInDate", b.getCheckInDate());
            m.put("checkOutDate", b.getCheckOutDate());
            m.put("actualCheckInTime", b.getActualCheckInTime());
            m.put("actualCheckOutTime", b.getActualCheckOutTime());
            m.put("roomRentTotal", b.getRoomRentTotal());
            m.put("foodOrdersTotal", b.getFoodOrdersTotal());
            m.put("grandTotal", b.getGrandTotal());
            m.put("paidAmount", b.getPaidAmount());
            m.put("pendingAmount", b.getPendingAmount());
            m.put("bookingStatus", b.getBookingStatus());
            m.put("paymentStatus", b.getPaymentStatus());
            m.put("paymentMode", b.getPaymentMode());
            m.put("accountActivated", b.isAccountActivated());
            res.add(m);
        }
        return res;
    }

    @PostMapping("/bookings")
    @Transactional
    public ResponseEntity<?> createBooking(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        Long roomId = Long.valueOf(req.get("roomId").toString());
        LocalDate inDate = LocalDate.parse(req.get("checkInDate").toString());
        LocalDate outDate = LocalDate.parse(req.get("checkOutDate").toString());

        if (!outDate.isAfter(inDate)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Check-out date must be after check-in date."));
        }

        HotelRoom room = roomRepository.findByIdAndPropertyId(roomId, propertyId)
                .orElseThrow(() -> new RuntimeException("Room not found!"));

        // Prevent double booking
        List<HotelBooking> active = bookingRepository.findByPropertyIdAndBookingStatusIn(
                propertyId, List.of("BOOKED", "CHECKED_IN"));
        boolean conflict = active.stream().anyMatch(b ->
                b.getRoomId().equals(roomId) &&
                b.getCheckInDate().isBefore(outDate) &&
                b.getCheckOutDate().isAfter(inDate)
        );
        if (conflict) {
            return ResponseEntity.badRequest().body(Map.of("error", "Room " + room.getRoomNumber() + " is already booked for selected dates."));
        }

        Map<String, Object> pricing = calculateDynamicRent(room, inDate, outDate);
        long nights = (long) pricing.get("totalNights");
        double roomRent = (double) pricing.get("calculatedRent");

        int extraPersons = req.get("extraPersons") != null ? Integer.parseInt(req.get("extraPersons").toString()) : 0;
        double extraCost = round2(extraPersons * room.getExtraPersonCharge() * nights);
        double grandTotal = round2(roomRent + extraCost);

        long count = bookingRepository.countByPropertyId(propertyId) + 1;
        String uniqueId;
        do {
            uniqueId = "HTL-" + propertyId + "-" + (100 + count++);
        } while (bookingRepository.findByBookingUniqueId(uniqueId).isPresent());

        boolean checkInNow = req.get("checkInNow") != null && Boolean.parseBoolean(req.get("checkInNow").toString());

        HotelBooking b = new HotelBooking();
        b.setBookingUniqueId(uniqueId);
        b.setRoomId(room.getId());
        b.setRoomNumber(room.getRoomNumber());
        b.setRoomType(room.getRoomType());
        b.setGuestName(req.get("guestName").toString());
        b.setGuestEmail(req.get("guestEmail").toString().trim().toLowerCase());
        b.setGuestPhone(req.get("guestPhone").toString());
        b.setExtraPersons(extraPersons);
        b.setExtraPersonCost(extraCost);
        b.setCheckInDate(inDate);
        b.setCheckOutDate(outDate);
        b.setRoomRentTotal(roomRent);
        b.setFoodOrdersTotal(0.0);
        b.setGrandTotal(grandTotal);
        b.setPaidAmount(0.0);
        b.setPendingAmount(grandTotal);
        b.setPaymentStatus("PENDING");
        b.setPropertyId(propertyId);

        if (req.get("idProofName") != null) b.setIdProofName(req.get("idProofName").toString());
        if (req.get("idProofData") != null) b.setIdProofData(req.get("idProofData").toString());

        if (checkInNow) {
            b.setBookingStatus("CHECKED_IN");
            b.setActualCheckInTime(LocalDateTime.now());
            room.setHousekeepingStatus("OCCUPIED");
            roomRepository.save(room);
        } else {
            b.setBookingStatus("BOOKED");
        }

        HotelBooking saved = bookingRepository.save(b);
        return ResponseEntity.ok(Map.of(
                "message", "Booking created successfully!",
                "bookingUniqueId", saved.getBookingUniqueId(),
                "grandTotal", saved.getGrandTotal()
        ));
    }

    @PatchMapping("/bookings/{id}/checkin")
    @Transactional
    public ResponseEntity<?> checkInGuest(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<HotelBooking> opt = bookingRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        HotelBooking b = opt.get();
        b.setBookingStatus("CHECKED_IN");
        b.setActualCheckInTime(LocalDateTime.now());
        bookingRepository.save(b);

        roomRepository.findById(b.getRoomId()).ifPresent(r -> {
            r.setHousekeepingStatus("OCCUPIED"); // Red
            roomRepository.save(r);
        });
        return ResponseEntity.ok(Map.of("message", "Guest checked in! Room marked OCCUPIED (Red)."));
    }

    @PatchMapping("/bookings/{id}/checkout")
    @Transactional
    public ResponseEntity<?> checkOutGuest(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<HotelBooking> opt = bookingRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        HotelBooking b = opt.get();
        b.setBookingStatus("CHECKED_OUT");
        b.setActualCheckOutTime(LocalDateTime.now());
        bookingRepository.save(b);

        roomRepository.findById(b.getRoomId()).ifPresent(r -> {
            r.setHousekeepingStatus("DIRTY"); // Yellow - Needs Cleaning
            roomRepository.save(r);
        });
        return ResponseEntity.ok(Map.of("message", "Guest checked out! Room marked NEEDS CLEANING (Yellow)."));
    }

    @GetMapping("/bookings/{id}/proof")
    public ResponseEntity<?> getGuestProof(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<HotelBooking> opt = bookingRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        HotelBooking b = opt.get();
        return ResponseEntity.ok(Map.of(
                "guestName", b.getGuestName(),
                "bookingUniqueId", b.getBookingUniqueId(),
                "idProofName", b.getIdProofName() != null ? b.getIdProofName() : "",
                "idProofData", b.getIdProofData() != null ? b.getIdProofData() : ""
        ));
    }

    @GetMapping("/bookings/{id}/invoice")
    public ResponseEntity<?> getConsolidatedInvoice(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<HotelBooking> opt = bookingRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        HotelBooking b = opt.get();
        List<RoomServiceOrder> orders = orderRepository.findByBookingIdOrderByOrderedAtDesc(b.getId());
        Property prop = propertyRepository.findById(propertyId).orElse(null);

        Map<String, Object> res = new HashMap<>();
        res.put("booking", b);
        res.put("orders", orders);
        res.put("property", prop);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/bookings/{id}/pay")
    @Transactional
    public ResponseEntity<?> payHotelBill(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        double amount = Double.parseDouble(req.get("amount").toString());
        String mode = req.get("paymentMode").toString();

        HotelBooking b = bookingRepository.findByIdAndPropertyId(id, propertyId)
                .orElseThrow(() -> new RuntimeException("Booking not found!"));
        if (amount <= 0) return ResponseEntity.badRequest().body(Map.of("error", "Payment amount must be greater than zero."));

        double newPaid = round2(b.getPaidAmount() + amount);
        double newPending = round2(Math.max(0.0, b.getGrandTotal() - newPaid));
        b.setPaidAmount(newPaid);
        b.setPendingAmount(newPending);
        b.setPaymentMode(mode);
        b.setPaymentStatus(newPending <= 0.0 ? "PAID" : "PARTIAL");
        return ResponseEntity.ok(bookingRepository.save(b));
    }

    // 4. HOTEL RESTAURANT MENU & ROOM SERVICE FOOD ORDERS (AUTO-ADDED TO ROOM BILL)
    @GetMapping("/menu")
    public List<HotelFoodMenu> getMenu(@RequestParam Long propertyId) {
        return menuRepository.findByPropertyIdOrderByCategoryAsc(propertyId);
    }

    @PostMapping("/menu")
    public HotelFoodMenu addMenuItem(@RequestBody HotelFoodMenu item) {
        return menuRepository.save(item);
    }

    @DeleteMapping("/menu/{id}")
    public ResponseEntity<?> deleteMenuItem(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<HotelFoodMenu> opt = menuRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        menuRepository.delete(opt.get());
        return ResponseEntity.ok(Map.of("message", "Menu item deleted."));
    }

    @GetMapping("/orders")
    public List<RoomServiceOrder> getOrders(@RequestParam Long propertyId) {
        return orderRepository.findByPropertyIdOrderByOrderedAtDesc(propertyId);
    }

    @PostMapping("/orders")
    @Transactional
    @SuppressWarnings("unchecked")
    public ResponseEntity<?> placeRoomServiceOrder(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        Long bookingId = Long.valueOf(req.get("bookingId").toString());
        List<Map<String, Object>> items = (List<Map<String, Object>>) req.get("items");

        if (items == null || items.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please select at least one food item."));
        }

        HotelBooking booking = bookingRepository.findByIdAndPropertyId(bookingId, propertyId)
                .orElseThrow(() -> new RuntimeException("Active booking not found!"));

        double orderTotal = 0.0;
        List<String> summaryParts = new ArrayList<>();

        for (Map<String, Object> it : items) {
            Long menuId = Long.valueOf(it.get("menuId").toString());
            int qty = Integer.parseInt(it.get("quantity").toString());
            if (qty <= 0) continue;

            HotelFoodMenu food = menuRepository.findByIdAndPropertyId(menuId, propertyId)
                    .orElseThrow(() -> new RuntimeException("Food item not found!"));
            orderTotal += food.getPrice() * qty;
            summaryParts.add(qty + "x " + food.getItemName());
        }

        if (summaryParts.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please enter valid item quantities."));
        }

        orderTotal = round2(orderTotal);
        long ordCount = orderRepository.countByPropertyId(propertyId) + 1;

        RoomServiceOrder order = new RoomServiceOrder();
        order.setOrderNumber("ORD-" + (100 + ordCount));
        order.setBookingId(booking.getId());
        order.setBookingUniqueId(booking.getBookingUniqueId());
        order.setRoomNumber(booking.getRoomNumber());
        order.setGuestName(booking.getGuestName());
        order.setItemsSummary(String.join(", ", summaryParts));
        order.setTotalAmount(orderTotal);
        order.setOrderStatus("PREPARING");
        order.setPropertyId(propertyId);
        RoomServiceOrder savedOrder = orderRepository.save(order);

        // Auto-add to Room Consolidated Bill
        booking.setFoodOrdersTotal(round2(booking.getFoodOrdersTotal() + orderTotal));
        booking.setGrandTotal(round2(booking.getRoomRentTotal() + booking.getExtraPersonCost() + booking.getFoodOrdersTotal()));
        booking.setPendingAmount(round2(Math.max(0.0, booking.getGrandTotal() - booking.getPaidAmount())));
        booking.setPaymentStatus(booking.getPendingAmount() <= 0.0 ? "PAID" : (booking.getPaidAmount() > 0 ? "PARTIAL" : "PENDING"));
        bookingRepository.save(booking);

        return ResponseEntity.ok(savedOrder);
    }

    @PatchMapping("/orders/{id}/deliver")
    public ResponseEntity<?> deliverOrder(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<RoomServiceOrder> opt = orderRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        RoomServiceOrder o = opt.get();
        o.setOrderStatus("DELIVERED");
        return ResponseEntity.ok(orderRepository.save(o));
    }

    // 5. HOTEL OWNER DASHBOARD & GUEST PORTAL
    @GetMapping("/owner-dashboard/{propertyId}")
    public Map<String, Object> getHotelOwnerDashboard(@PathVariable Long propertyId) {
        List<HotelRoom> rooms = roomRepository.findByPropertyIdOrderByRoomNumberAsc(propertyId);
        List<HotelBooking> bookings = bookingRepository.findByPropertyIdOrderByIdDesc(propertyId);
        List<RoomServiceOrder> orders = orderRepository.findByPropertyIdOrderByOrderedAtDesc(propertyId);

        long cleanCount = rooms.stream().filter(r -> "CLEAN".equals(r.getHousekeepingStatus())).count();
        long occupiedCount = rooms.stream().filter(r -> "OCCUPIED".equals(r.getHousekeepingStatus())).count();
        long dirtyCount = rooms.stream().filter(r -> "DIRTY".equals(r.getHousekeepingStatus())).count();

        double totalCollected = bookings.stream().mapToDouble(HotelBooking::getPaidAmount).sum();
        double totalPending = bookings.stream().mapToDouble(HotelBooking::getPendingAmount).sum();
        long activeCheckedIn = bookings.stream().filter(b -> "CHECKED_IN".equals(b.getBookingStatus())).count();
        long pendingOrders = orders.stream().filter(o -> "PREPARING".equals(o.getOrderStatus())).count();

        Map<String, Object> res = new HashMap<>();
        res.put("totalRooms", rooms.size());
        res.put("cleanCount", cleanCount);
        res.put("occupiedCount", occupiedCount);
        res.put("dirtyCount", dirtyCount);
        res.put("activeCheckedIn", activeCheckedIn);
        res.put("totalCollected", round2(totalCollected));
        res.put("totalPending", round2(totalPending));
        res.put("pendingOrders", pendingOrders);
        res.put("rooms", rooms);
        res.put("recentBookings", bookings.size() > 5 ? bookings.subList(0, 5) : bookings);
        return res;
    }

    @GetMapping("/guest-dashboard/{bookingId}")
    public ResponseEntity<?> getGuestPortal(@PathVariable Long bookingId) {
        Optional<HotelBooking> opt = bookingRepository.findById(bookingId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        HotelBooking b = opt.get();
        HotelRoom room = roomRepository.findById(b.getRoomId()).orElse(null);
        Property prop = propertyRepository.findById(b.getPropertyId()).orElse(null);
        List<HotelFoodMenu> menu = menuRepository.findByPropertyIdOrderByCategoryAsc(b.getPropertyId())
                .stream().filter(HotelFoodMenu::isAvailable).toList();
        List<RoomServiceOrder> myOrders = orderRepository.findByBookingIdOrderByOrderedAtDesc(b.getId());

        Map<String, Object> res = new HashMap<>();
        res.put("booking", b);
        res.put("room", room);
        res.put("property", prop);
        res.put("menu", menu);
        res.put("orders", myOrders);
        return ResponseEntity.ok(res);
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}