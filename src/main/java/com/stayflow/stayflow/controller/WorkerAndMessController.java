package com.stayflow.stayflow.controller;

import com.stayflow.stayflow.entity.FoodReview;
import com.stayflow.stayflow.entity.MessMenu;
import com.stayflow.stayflow.entity.Worker;
import com.stayflow.stayflow.entity.WorkerAttendance;
import com.stayflow.stayflow.repository.FoodReviewRepository;
import com.stayflow.stayflow.repository.MessMenuRepository;
import com.stayflow.stayflow.repository.WorkerAttendanceRepository;
import com.stayflow.stayflow.repository.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/ops")
@CrossOrigin("*")
public class WorkerAndMessController {

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private WorkerAttendanceRepository attendanceRepository;

    @Autowired
    private MessMenuRepository messMenuRepository;

    @Autowired
    private FoodReviewRepository foodReviewRepository;

    // --- WORKERS ---
    @GetMapping("/workers")
    public List<Worker> getWorkers(@RequestParam Long propertyId) {
        return workerRepository.findByPropertyIdOrderByIdDesc(propertyId);
    }

    @PostMapping("/workers")
    public Worker addWorker(@RequestBody Worker worker) {
        return workerRepository.save(worker);
    }

    @DeleteMapping("/workers/{id}")
    public ResponseEntity<?> deleteWorker(@PathVariable Long id, @RequestParam Long propertyId) {
        Optional<Worker> opt = workerRepository.findByIdAndPropertyId(id, propertyId);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        workerRepository.delete(opt.get());
        return ResponseEntity.ok(Map.of("message", "Worker deleted"));
    }

    // --- WORKER ATTENDANCE ---
    @GetMapping("/attendance")
    public List<WorkerAttendance> getAttendanceByDate(
            @RequestParam Long propertyId,
            @RequestParam(required = false) String date) {
        LocalDate d = (date != null && !date.isBlank()) ? LocalDate.parse(date) : LocalDate.now();
        return attendanceRepository.findByPropertyIdAndAttendanceDateOrderByIdDesc(propertyId, d);
    }

    @PostMapping("/attendance")
    public ResponseEntity<?> markAttendance(@RequestBody Map<String, Object> req) {
        Long propertyId = Long.valueOf(req.get("propertyId").toString());
        Long workerId = Long.valueOf(req.get("workerId").toString());
        String status = req.get("status").toString();
        LocalDate date = req.get("date") != null && !req.get("date").toString().isBlank()
                ? LocalDate.parse(req.get("date").toString())
                : LocalDate.now();

        Worker worker = workerRepository.findByIdAndPropertyId(workerId, propertyId)
                .orElseThrow(() -> new RuntimeException("Worker not found"));

        Optional<WorkerAttendance> existing = attendanceRepository.findByWorkerIdAndAttendanceDate(workerId, date);
        WorkerAttendance att = existing.orElse(new WorkerAttendance());
        att.setWorkerId(worker.getId());
        att.setWorkerName(worker.getFullName());
        att.setWorkerRole(worker.getRole());
        att.setAttendanceDate(date);
        att.setStatus(status);
        att.setPropertyId(propertyId);

        return ResponseEntity.ok(attendanceRepository.save(att));
    }

    // --- MESS MENU ---
    @GetMapping("/mess/today")
    public ResponseEntity<?> getTodayMenu(@RequestParam Long propertyId) {
        Optional<MessMenu> today = messMenuRepository.findByPropertyIdAndMenuDate(propertyId, LocalDate.now());
        if (today.isPresent()) {
            return ResponseEntity.ok(today.get());
        }
        List<MessMenu> all = messMenuRepository.findByPropertyIdOrderByMenuDateDesc(propertyId);
        return ResponseEntity.ok(all.isEmpty() ? Map.of() : all.get(0));
    }

    @PostMapping("/mess")
    public MessMenu saveMessMenu(@RequestBody MessMenu menu) {
        if (menu.getMenuDate() == null) menu.setMenuDate(LocalDate.now());
        Optional<MessMenu> existing = messMenuRepository.findByPropertyIdAndMenuDate(menu.getPropertyId(), menu.getMenuDate());
        if (existing.isPresent()) {
            MessMenu m = existing.get();
            m.setBreakfast(menu.getBreakfast());
            m.setLunch(menu.getLunch());
            m.setSnacks(menu.getSnacks());
            m.setDinner(menu.getDinner());
            return messMenuRepository.save(m);
        }
        return messMenuRepository.save(menu);
    }

    // --- FOOD REVIEWS ---
    @GetMapping("/reviews")
    public Map<String, Object> getFoodReviews(@RequestParam Long propertyId) {
        List<FoodReview> reviews = foodReviewRepository.findByPropertyIdOrderByCreatedAtDesc(propertyId);
        double avg = reviews.stream().mapToInt(FoodReview::getRating).average().orElse(0.0);
        return Map.of(
                "reviews", reviews,
                "averageRating", Math.round(avg * 10.0) / 10.0,
                "totalReviews", reviews.size()
        );
    }

    @PostMapping("/reviews")
    public FoodReview addFoodReview(@RequestBody FoodReview review) {
        if (review.getReviewDate() == null) review.setReviewDate(LocalDate.now());
        return foodReviewRepository.save(review);
    }
}