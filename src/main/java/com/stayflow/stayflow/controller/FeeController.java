package com.stayflow.stayflow.controller;

import com.stayflow.stayflow.entity.FeeRecord;
import com.stayflow.stayflow.repository.FeeRecordRepository;
import com.stayflow.stayflow.service.FeeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fees")
@CrossOrigin("*")
public class FeeController {

    @Autowired
    private FeeService feeService;

    @Autowired
    private FeeRecordRepository feeRecordRepository;

    // Month-wise & Year-wise Filtered Fee List + Stats
    @GetMapping
    public Map<String, Object> getFees(
            @RequestParam Long propertyId,
            @RequestParam(required = false, defaultValue = "0") int month,
            @RequestParam(required = false, defaultValue = "0") int year) {

        List<FeeRecord> records;
        if (month > 0 && year > 0) {
            records = feeRecordRepository.findByPropertyIdAndBillingMonthAndBillingYearOrderByIdDesc(propertyId, month, year);
        } else if (year > 0) {
            records = feeRecordRepository.findByPropertyIdAndBillingYearOrderByIdDesc(propertyId, year);
        } else if (month > 0) {
            records = feeRecordRepository.findByPropertyIdOrderByIdDesc(propertyId)
                    .stream().filter(f -> f.getBillingMonth() == month).toList();
        } else {
            records = feeRecordRepository.findByPropertyIdOrderByIdDesc(propertyId);
        }

        int paidCount = 0;
        int unpaidCount = 0;
        double totalCollected = 0.0;
        double totalPending = 0.0;

        for (FeeRecord f : records) {
            totalCollected += f.getPaidAmount();
            if ("PAID".equals(f.getStatus())) {
                paidCount++;
            } else if ("PENDING".equals(f.getStatus()) || "PARTIAL".equals(f.getStatus())) {
                unpaidCount++;
                totalPending += f.getPendingAmount();
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("records", records);
        res.put("paidCount", paidCount);
        res.put("unpaidCount", unpaidCount);
        res.put("totalCollected", Math.round(totalCollected * 100.0) / 100.0);
        res.put("totalPending", Math.round(totalPending * 100.0) / 100.0);
        return res;
    }

    @PostMapping("/generate")
    public ResponseEntity<?> generateFees(@RequestBody Map<String, Object> req) {
        try {
            Long propertyId = Long.valueOf(req.get("propertyId").toString());
            int month = Integer.parseInt(req.get("month").toString());
            int year = Integer.parseInt(req.get("year").toString());
            return ResponseEntity.ok(feeService.generateMonthlyFees(propertyId, month, year));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<?> payFee(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        try {
            Long propertyId = Long.valueOf(req.get("propertyId").toString());
            double amount = Double.parseDouble(req.get("amount").toString());
            String paymentMode = req.get("paymentMode").toString();
            return ResponseEntity.ok(feeService.recordPayment(id, propertyId, amount, paymentMode));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/alert")
    public ResponseEntity<?> sendAlert(@PathVariable Long id, @RequestParam Long propertyId) {
        try {
            return ResponseEntity.ok(feeService.sendFeeAlert(id, propertyId));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}