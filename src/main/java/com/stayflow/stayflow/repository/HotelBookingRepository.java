package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.HotelBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HotelBookingRepository extends JpaRepository<HotelBooking, Long> {
    List<HotelBooking> findByPropertyIdOrderByIdDesc(Long propertyId);
    List<HotelBooking> findByPropertyIdAndBookingStatusIn(Long propertyId, List<String> statuses);
    Optional<HotelBooking> findByBookingUniqueIdAndGuestEmail(String bookingUniqueId, String guestEmail);
    Optional<HotelBooking> findByBookingUniqueId(String bookingUniqueId);
    Optional<HotelBooking> findByIdAndPropertyId(Long id, Long propertyId);
    long countByPropertyId(Long propertyId);
}