package com.stayflow.stayflow.repository;

import com.stayflow.stayflow.entity.FoodReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface FoodReviewRepository extends JpaRepository<FoodReview, Long> {
    List<FoodReview> findByPropertyIdOrderByCreatedAtDesc(Long propertyId);
    List<FoodReview> findByPropertyIdAndReviewDateOrderByCreatedAtDesc(Long propertyId, LocalDate reviewDate);
    List<FoodReview> findByHostelerIdOrderByCreatedAtDesc(Long hostelerId);
}