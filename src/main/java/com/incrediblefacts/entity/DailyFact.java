package com.incrediblefacts.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class DailyFact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String text;

    private LocalDate date = LocalDate.now();

    // Getters and Setters
    public Long getId() { return id; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
}
