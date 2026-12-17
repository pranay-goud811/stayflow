package com.stayflow.stayflow.service;

import com.stayflow.stayflow.entity.FeeRecord;
import com.stayflow.stayflow.entity.Hosteler;
import com.stayflow.stayflow.entity.Property;
import com.stayflow.stayflow.repository.FeeRecordRepository;
import com.stayflow.stayflow.repository.HostelerRepository;
import com.stayflow.stayflow.repository.PropertyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class FeeService {

    @Autowired
    private FeeRecordRepository feeRecordRepository;

    @Autowired
    private HostelerRepository hostelerRepository;

    @Autowired
    private PropertyRepository propertyRepository;

    @Autowired
    private EmailService emailService;

    @Transactional
    public Map<String, Object> generateMonthlyFees(Long propertyId, int month, int year) {
        Property prop = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new RuntimeException("Property not found"));

        List<Hosteler> activeHostelers = hostelerRepository.findByPropertyIdOrderByIdDesc(propertyId)
                .stream()
                .filter(h -> "ACTIVE".equals(h.getStatus()))
                .toList();

        String monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + year;
        int dueDay = Math.min(Math.max(prop.getDueDayOfMonth(), 1), 28);
        LocalDate dueDate = LocalDate.of(year, month, dueDay);

        int generatedCount = 0;
        long billCounter = feeRecordRepository.countByPropertyId(propertyId);

        for (Hosteler h : activeHostelers) {
            if (feeRecordRepository.findByHostelerIdAndBillingMonthAndBillingYear(h.getId(), month, year).isPresent()) {
                continue;
            }

            List<FeeRecord> history = feeRecordRepository.findByHostelerIdOrderByBillingYearDescBillingMonthDesc(h.getId());
            double previousDue = 0.0;
            for (FeeRecord old : history) {
                boolean isEarlier = (old.getBillingYear() < year) || (old.getBillingYear() == year && old.getBillingMonth() < month);
                if (isEarlier && old.getPendingAmount() > 0) {
                    previousDue += old.getPendingAmount();
                    old.setPendingAmount(0.0);
                    old.setStatus("CARRIED_FORWARD");
                    feeRecordRepository.save(old);
                }
            }

            double currentFee = h.getMonthlyFee();
            double totalPayable = round2(currentFee + previousDue);

            FeeRecord bill = new FeeRecord();
            bill.setBillNumber("FEE-" + (1001 + billCounter++));
            bill.setHostelerId(h.getId());
            bill.setHostelUniqueId(h.getHostelUniqueId());
            bill.setHostelerName(h.getFullName());
            bill.setRoomNumber(h.getRoomNumber());
            bill.setBillingMonth(month);
            bill.setBillingYear(year);
            bill.setMonthLabel(monthName);
            bill.setCurrentMonthFee(round2(currentFee));
            bill.setPreviousDue(round2(previousDue));
            bill.setTotalPayable(totalPayable);
            bill.setPaidAmount(0.0);
            bill.setPendingAmount(totalPayable);
            bill.setStatus("PENDING");
            bill.setPaymentMode("NONE");
            bill.setDueDate(dueDate);
            bill.setPropertyId(propertyId);

            feeRecordRepository.save(bill);
            generatedCount++;
        }

        return Map.of(
                "message", generatedCount + " monthly fee bills generated for " + monthName + "!",
                "generatedCount", generatedCount
        );
    }

    @Transactional
    public FeeRecord recordPayment(Long feeId, Long propertyId, double amount, String paymentMode) {
        FeeRecord bill = feeRecordRepository.findByIdAndPropertyId(feeId, propertyId)
                .orElseThrow(() -> new RuntimeException("Fee record not found!"));

        if (amount <= 0) {
            throw new RuntimeException("Payment amount must be greater than zero.");
        }

        double newPaid = round2(bill.getPaidAmount() + amount);
        double newPending = round2(Math.max(0.0, bill.getTotalPayable() - newPaid));

        bill.setPaidAmount(newPaid);
        bill.setPendingAmount(newPending);
        bill.setPaymentMode(paymentMode);
        bill.setPaidDate(LocalDate.now());
        bill.setStatus(newPending <= 0.0 ? "PAID" : "PARTIAL");

        return feeRecordRepository.save(bill);
    }

    public Map<String, Object> sendFeeAlert(Long feeId, Long propertyId) {
        FeeRecord bill = feeRecordRepository.findByIdAndPropertyId(feeId, propertyId)
                .orElseThrow(() -> new RuntimeException("Fee record not found!"));

        Hosteler h = hostelerRepository.findByIdAndPropertyId(bill.getHostelerId(), propertyId)
                .orElseThrow(() -> new RuntimeException("Hosteler not found!"));

        Property prop = propertyRepository.findById(propertyId).orElse(null);
        String hostelName = prop != null ? prop.getPropertyName() : "StayFlow Hostel";

        String subject = "⚠️ Hostel Fee Reminder (" + bill.getMonthLabel() + ") - " + hostelName;
        String message = "Dear " + (h.getParentName() != null && !h.getParentName().isBlank() ? h.getParentName() : "Parent/Student") + ",\n\n"
                + "Hostel fee for " + h.getFullName() + " (ID: " + h.getHostelUniqueId() + ", Room: " + h.getRoomNumber() + ") "
                + "for " + bill.getMonthLabel() + " at " + hostelName + " is pending.\n\n"
                + "• Current Month Fee: Rs." + bill.getCurrentMonthFee() + "\n"
                + "• Previous Unpaid Due: Rs." + bill.getPreviousDue() + "\n"
                + "• Already Paid: Rs." + bill.getPaidAmount() + "\n"
                + "• TOTAL PENDING DUE: Rs." + bill.getPendingAmount() + "\n"
                + "• Due Date: " + bill.getDueDate() + "\n\n"
                + "Kindly clear the pending dues at the earliest.\nRegards,\n" + hostelName;

        boolean studentEmailed = emailService.sendEmail(h.getEmail(), subject, message);
        boolean parentEmailed = emailService.sendEmail(h.getParentEmail(), subject, message);

        Map<String, Object> res = new HashMap<>();
        res.put("alertText", message);
        res.put("studentName", h.getFullName());
        res.put("studentPhone", h.getPhone());
        res.put("studentEmail", h.getEmail());
        res.put("parentName", h.getParentName());
        res.put("parentPhone", h.getParentPhone());
        res.put("parentEmail", h.getParentEmail());
        res.put("studentEmailed", studentEmailed);
        res.put("parentEmailed", parentEmailed);
        return res;
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}