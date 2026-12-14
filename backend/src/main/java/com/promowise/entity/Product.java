package com.promowise.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true)
    private String sku;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @NotBlank
    @Column(nullable = false)
    private String category;

    @NotBlank
    @Column(nullable = false)
    private String brand;

    @DecimalMin("0.01")
    @Column(nullable = false)
    private double unitCost;

    @DecimalMin("0.01")
    @Column(nullable = false)
    private double sellingPrice;

    @Min(0)
    private int baseMonthlyDemand;

    @Column(length = 500)
    private String description;

    private boolean active = true;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Product() {}

    public double getProfitMarginPercent() {
        if (sellingPrice <= 0) return 0.0;
        return Math.round(((sellingPrice - unitCost) / sellingPrice) * 10000.0) / 100.0;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public double getUnitCost() { return unitCost; }
    public void setUnitCost(double unitCost) { this.unitCost = unitCost; }

    public double getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(double sellingPrice) { this.sellingPrice = sellingPrice; }

    public int getBaseMonthlyDemand() { return baseMonthlyDemand; }
    public void setBaseMonthlyDemand(int baseMonthlyDemand) { this.baseMonthlyDemand = baseMonthlyDemand; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
