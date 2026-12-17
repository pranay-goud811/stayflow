package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.AmenityBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AmenityBookingRepository extends JpaRepository<AmenityBooking, Long> {
    List<AmenityBooking> findByPropertyIdAndBookingDateOrderByIdDesc(Long propertyId, LocalDate bookingDate);
    List<AmenityBooking> findByResidentIdOrderByBookingDateDesc(Long residentId);
    Optional<AmenityBooking> findByPropertyIdAndAmenityNameAndBookingDateAndTimeSlotAndStatus(
            Long propertyId, String amenityName, LocalDate bookingDate, String timeSlot, String status);
    Optional<AmenityBooking> findByIdAndPropertyId(Long id, Long propertyId);
}