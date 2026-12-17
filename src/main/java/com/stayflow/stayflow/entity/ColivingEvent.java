package com.stayflow.stayflow.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "coliving_events")
public class ColivingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    private String category; // Movie Night, Game Night, Fitness, Dinner, Networking
    private LocalDate eventDate;
    private String eventTime;
    private String venue;
    private String description;

    private int rsvpCount = 0;

    @Column(columnDefinition = "TEXT")
    private String rsvpResidentIds = "";

    @Column(columnDefinition = "TEXT")
    private String rsvpNames = "";

    @Column(nullable = false)
    private Long propertyId;

    public ColivingEvent() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }

    public String getEventTime() { return eventTime; }
    public void setEventTime(String eventTime) { this.eventTime = eventTime; }

    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getRsvpCount() { return rsvpCount; }
    public void setRsvpCount(int rsvpCount) { this.rsvpCount = rsvpCount; }

    public String getRsvpResidentIds() { return rsvpResidentIds; }
    public void setRsvpResidentIds(String rsvpResidentIds) { this.rsvpResidentIds = rsvpResidentIds; }

    public String getRsvpNames() { return rsvpNames; }
    public void setRsvpNames(String rsvpNames) { this.rsvpNames = rsvpNames; }

    public Long getPropertyId() { return propertyId; }
    public void setPropertyId(Long propertyId) { this.propertyId = propertyId; }
}