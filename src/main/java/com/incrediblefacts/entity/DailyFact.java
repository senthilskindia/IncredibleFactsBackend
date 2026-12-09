package com.incrediblefacts.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class DailyFact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String text;

    // Optional longer explanation shown on the app's fact detail screen.
    @Column(columnDefinition = "TEXT")
    private String description;

    private LocalDate date = LocalDate.now();

    // Getters and Setters
    public Long getId() { return id; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
}
