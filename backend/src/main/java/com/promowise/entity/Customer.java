package com.promowise.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @Email
    @NotBlank
    @Column(nullable = false, unique = true)
    private String email;

    @NotBlank
    @Column(nullable = false)
    private String region;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CustomerSegment segment = CustomerSegment.NEW;

    private int recencyDays;
    private int frequency;
    private double monetaryValue;
    private double averageOrderValue;
    private double purchaseFrequencyPerMonth;

    @Column(length = 500)
    private String preferredCategories;

    private double discountSensitivity;

    private LocalDate lastPurchaseDate;
    private LocalDateTime createdAt = LocalDateTime.now();
    private boolean syntheticData = true;

    public Customer() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public CustomerSegment getSegment() { return segment; }
    public void setSegment(CustomerSegment segment) { this.segment = segment; }

    public int getRecencyDays() { return recencyDays; }
    public void setRecencyDays(int recencyDays) { this.recencyDays = recencyDays; }

    public int getFrequency() { return frequency; }
    public void setFrequency(int frequency) { this.frequency = frequency; }

    public double getMonetaryValue() { return monetaryValue; }
    public void setMonetaryValue(double monetaryValue) { this.monetaryValue = monetaryValue; }

    public double getAverageOrderValue() { return averageOrderValue; }
    public void setAverageOrderValue(double averageOrderValue) { this.averageOrderValue = averageOrderValue; }

    public double getPurchaseFrequencyPerMonth() { return purchaseFrequencyPerMonth; }
    public void setPurchaseFrequencyPerMonth(double purchaseFrequencyPerMonth) { this.purchaseFrequencyPerMonth = purchaseFrequencyPerMonth; }

    public String getPreferredCategories() { return preferredCategories; }
    public void setPreferredCategories(String preferredCategories) { this.preferredCategories = preferredCategories; }

    public double getDiscountSensitivity() { return discountSensitivity; }
    public void setDiscountSensitivity(double discountSensitivity) { this.discountSensitivity = discountSensitivity; }

    public LocalDate getLastPurchaseDate() { return lastPurchaseDate; }
    public void setLastPurchaseDate(LocalDate lastPurchaseDate) { this.lastPurchaseDate = lastPurchaseDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public boolean isSyntheticData() { return syntheticData; }
    public void setSyntheticData(boolean syntheticData) { this.syntheticData = syntheticData; }
}
