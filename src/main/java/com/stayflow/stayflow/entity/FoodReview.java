package com.stayflow.stayflow.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "food_reviews")
public class FoodReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate reviewDate = LocalDate.now();
    private String mealType; // Breakfast, Lunch, Snacks, Dinner, Overall
    private int rating; // 1 to 5
    private String comment;

    private Long hostelerId;
    private String hostelerName;
    private String roomNumber;

    @Column(nullable = false)
    private Long propertyId;

    private LocalDateTime createdAt = LocalDateTime.now();

    public FoodReview() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDate getReviewDate() { return reviewDate; }
    public void setReviewDate(LocalDate reviewDate) { this.reviewDate = reviewDate; }

    public String getMealType() { return mealType; }
    public void setMealType(String mealType) { this.mealType = mealType; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Long getHostelerId() { return hostelerId; }
    public void setHostelerId(Long hostelerId) { this.hostelerId = hostelerId; }

    public String getHostelerName() { return hostelerName; }
    public void setHostelerName(String hostelerName) { this.hostelerName = hostelerName; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}