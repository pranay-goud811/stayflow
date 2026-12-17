package com.stayflow.stayflow.controller;

import com.stayflow.stayflow.entity.*;
import com.stayflow.stayflow.repository.*;
import com.stayflow.stayflow.service.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin("*")
public class AuthController {

    @Autowired private PropertyRepository propertyRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private HostelerRepository hostelerRepository;
    @Autowired private PgResidentRepository pgResidentRepository;
    @Autowired private ColivingResidentRepository colivingResidentRepository;
    @Autowired private HotelBookingRepository hotelBookingRepository;

    @PostMapping("/owner-signup")
    public ResponseEntity<?> ownerSignup(@RequestBody Map<String, Object> req) {
        String ownerName = req.get("ownerName").toString();
        String propertyName = req.get("propertyName").toString();
        String email = req.get("email").toString().trim().toLowerCase();
        String phone = req.get("phone").toString();
        String password = req.get("password").toString();
        String propertyType = req.getOrDefault("propertyType", "HOSTEL").toString().toUpperCase();

        if (propertyRepository.findByEmailAndPropertyType(email, propertyType).isPresent()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "An owner account already exists for " + propertyType + " with this email.")
            );
        }

        String city = req.get("city") != null && !req.get("city").toString().isBlank() ? req.get("city").toString().trim() : "Hyderabad";
        String area = req.get("area") != null && !req.get("area").toString().isBlank() ? req.get("area").toString().trim() : "City Center";

        Property prop = new Property();
        prop.setOwnerName(ownerName);
        prop.setPropertyName(propertyName);
        prop.setEmail(email);
        prop.setPhone(phone);
        prop.setPropertyType(propertyType);
        prop.setCity(city);
        prop.setArea(area);
        prop.setAddress(area + ", " + city);
        if (req.get("latitude") != null && !req.get("latitude").toString().isBlank()) {
            prop.setLatitude(Double.parseDouble(req.get("latitude").toString()));
        }
        if (req.get("longitude") != null && !req.get("longitude").toString().isBlank()) {
            prop.setLongitude(Double.parseDouble(req.get("longitude").toString()));
        }
        prop.setPlanType("FREE");
        Property savedProp = propertyRepository.save(prop);

        User owner = new User();
        owner.setFullName(ownerName);
        owner.setEmail(email);
        owner.setPhone(phone);
        owner.setPassword(PasswordUtil.hashPassword(password));
        owner.setRole("OWNER");
        owner.setPropertyType(propertyType);
        owner.setPropertyId(savedProp.getId());
        userRepository.save(owner);

        return ResponseEntity.ok(Map.of(
                "message", propertyType + " Owner registered successfully!",
                "propertyType", propertyType
        ));
    }

    @PostMapping({"/hosteler-signup", "/resident-signup"})
    public ResponseEntity<?> residentSignup(@RequestBody Map<String, String> req) {
        String uniqueId = req.get("hostelUniqueId").trim().toUpperCase();
        String email = req.get("email").trim().toLowerCase();
        String password = req.get("password");

        Optional<Hosteler> hostelerOpt = hostelerRepository.findByHostelUniqueIdAndEmail(uniqueId, email);
        if (hostelerOpt.isPresent()) {
            Hosteler h = hostelerOpt.get();
            if (h.isAccountActivated()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Account is already activated. Please sign in directly."));
            }
            User u = new User();
            u.setFullName(h.getFullName());
            u.setEmail(email);
            u.setPhone(h.getPhone());
            u.setPassword(PasswordUtil.hashPassword(password));
            u.setRole("HOSTELER");
            u.setPropertyType("HOSTEL");
            u.setPropertyId(h.getPropertyId());
            u.setHostelUniqueId(h.getHostelUniqueId());
            userRepository.save(u);
            h.setAccountActivated(true);
            hostelerRepository.save(h);
            return ResponseEntity.ok(Map.of("message", "Hosteler account activated successfully! You can now sign in."));
        }

        Optional<PgResident> pgOpt = pgResidentRepository.findByPgUniqueIdAndEmail(uniqueId, email);
        if (pgOpt.isPresent()) {
            PgResident pg = pgOpt.get();
            if (pg.isAccountActivated()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Account is already activated. Please sign in directly."));
            }
            User u = new User();
            u.setFullName(pg.getFullName());
            u.setEmail(email);
            u.setPhone(pg.getPhone());
            u.setPassword(PasswordUtil.hashPassword(password));
            u.setRole("PG_RESIDENT");
            u.setPropertyType("PG");
            u.setPropertyId(pg.getPropertyId());
            u.setHostelUniqueId(pg.getPgUniqueId());
            userRepository.save(u);
            pg.setAccountActivated(true);
            pgResidentRepository.save(pg);
            return ResponseEntity.ok(Map.of("message", "PG Resident account activated successfully! You can now sign in."));
        }

        Optional<ColivingResident> clOpt = colivingResidentRepository.findByColivingUniqueIdAndEmail(uniqueId, email);
        if (clOpt.isPresent()) {
            ColivingResident cl = clOpt.get();
            if (cl.isAccountActivated()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Account is already activated. Please sign in directly."));
            }
            User u = new User();
            u.setFullName(cl.getFullName());
            u.setEmail(email);
            u.setPhone(cl.getPhone());
            u.setPassword(PasswordUtil.hashPassword(password));
            u.setRole("COLIVING_RESIDENT");
            u.setPropertyType("COLIVING");
            u.setPropertyId(cl.getPropertyId());
            u.setHostelUniqueId(cl.getColivingUniqueId());
            userRepository.save(u);
            cl.setAccountActivated(true);
            colivingResidentRepository.save(cl);
            return ResponseEntity.ok(Map.of("message", "Co-Living account activated successfully! You can now sign in."));
        }

        Optional<HotelBooking> htlOpt = hotelBookingRepository.findByBookingUniqueIdAndGuestEmail(uniqueId, email);
        if (htlOpt.isPresent()) {
            HotelBooking b = htlOpt.get();
            if (b.isAccountActivated()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Account is already activated. Please sign in directly."));
            }
            User u = new User();
            u.setFullName(b.getGuestName());
            u.setEmail(email);
            u.setPhone(b.getGuestPhone());
            u.setPassword(PasswordUtil.hashPassword(password));
            u.setRole("HOTEL_GUEST");
            u.setPropertyType("HOTEL");
            u.setPropertyId(b.getPropertyId());
            u.setHostelUniqueId(b.getBookingUniqueId());
            userRepository.save(u);
            b.setAccountActivated(true);
            hotelBookingRepository.save(b);
            return ResponseEntity.ok(Map.of("message", "Hotel Guest account activated successfully! You can now sign in."));
        }

        return ResponseEntity.badRequest().body(Map.of("error", "Unique ID or Email does not match our property records."));
    }

    // SMART EMAIL + PASSWORD LOGIN (Auto-detects single vs multiple accounts!)
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> req) {
        String email = req.get("email").trim().toLowerCase();
        String password = req.get("password");

        List<User> allByEmail = userRepository.findByEmail(email);
        List<User> matched = new ArrayList<>();
        for (User u : allByEmail) {
            if (PasswordUtil.verifyPassword(password, u.getPassword())) {
                if (!u.getPassword().startsWith("HASH$")) {
                    u.setPassword(PasswordUtil.hashPassword(password));
                    userRepository.save(u);
                }
                matched.add(u);
            }
        }

        if (matched.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid email or password!"));
        }

        if (matched.size() == 1) {
            return ResponseEntity.ok(buildLoginPayload(matched.get(0)));
        }

        // Multiple accounts share same email + password (e.g., Hostel + Hotel)
        List<Map<String, Object>> accounts = new ArrayList<>();
        for (User u : matched) {
            accounts.add(buildLoginPayload(u));
        }
        return ResponseEntity.ok(Map.of(
                "multipleAccounts", true,
                "accounts", accounts
        ));
    }

    private Map<String, Object> buildLoginPayload(User user) {
        Map<String, Object> res = new HashMap<>();
        res.put("userId", user.getId());
        res.put("fullName", user.getFullName());
        res.put("email", user.getEmail());
        res.put("role", user.getRole());
        res.put("propertyType", user.getPropertyType());
        res.put("propertyId", user.getPropertyId());
        res.put("hostelUniqueId", user.getHostelUniqueId());

        if (user.getPropertyId() != null) {
            Property prop = propertyRepository.findById(user.getPropertyId()).orElse(null);
            if (prop != null) {
                res.put("propertyName", prop.getPropertyName());
                res.put("planType", prop.getPlanType());
                if (user.getPropertyType() == null) {
                    res.put("propertyType", prop.getPropertyType());
                }
            }
        }

        if ("HOSTELER".equals(user.getRole()) && user.getHostelUniqueId() != null) {
            hostelerRepository.findByHostelUniqueId(user.getHostelUniqueId()).ifPresent(h -> {
                res.put("hostelerId", h.getId());
                res.put("roomNumber", h.getRoomNumber());
            });
        } else if ("PG_RESIDENT".equals(user.getRole()) && user.getHostelUniqueId() != null) {
            pgResidentRepository.findByPgUniqueId(user.getHostelUniqueId()).ifPresent(pg -> {
                res.put("pgResidentId", pg.getId());
                res.put("roomNumber", pg.getRoomNumber());
                res.put("withFood", pg.isWithFood());
                res.put("workShift", pg.getWorkShift());
            });
        } else if ("COLIVING_RESIDENT".equals(user.getRole()) && user.getHostelUniqueId() != null) {
            colivingResidentRepository.findByColivingUniqueId(user.getHostelUniqueId()).ifPresent(cl -> {
                res.put("colivingResidentId", cl.getId());
                res.put("roomNumber", cl.getRoomNumber());
            });
        } else if ("HOTEL_GUEST".equals(user.getRole()) && user.getHostelUniqueId() != null) {
            hotelBookingRepository.findByBookingUniqueId(user.getHostelUniqueId()).ifPresent(b -> {
                res.put("hotelBookingId", b.getId());
                res.put("roomNumber", b.getRoomNumber());
            });
        }

        return res;
    }
}