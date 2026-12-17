package com.stayflow.stayflow.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "hotel_food_menu")
public class HotelFoodMenu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String itemName;

    private String category = "Main Course"; // Breakfast, Starters, Main Course, Beverages, Desserts
    private double price;
    private boolean available = true;

    @Column(nullable = false)
    private Long propertyId;

    public HotelFoodMenu() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
}