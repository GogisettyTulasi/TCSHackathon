package com.promowise.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public final class ProductDtos {

    private ProductDtos() {}

    public record ProductDto(
        Long id,
        String sku,
        String name,
        String category,
        String brand,
        double unitCost,
        double sellingPrice,
        double profitMarginPercent,
        int baseMonthlyDemand,
        String description,
        boolean active
    ) {}

    public static class ProductRequestDto {
        @NotBlank(message = "SKU is required")
        private String sku;

        @NotBlank(message = "Product name is required")
        private String name;

        @NotBlank(message = "Category is required")
        private String category;

        @NotBlank(message = "Brand is required")
        private String brand;

        @DecimalMin(value = "0.01", message = "Unit cost must be positive")
        private double unitCost;

        @DecimalMin(value = "0.01", message = "Selling price must be positive")
        private double sellingPrice;

        @Min(value = 1, message = "Base monthly demand must be at least 1")
        private int baseMonthlyDemand = 60;

        private String description;
        private boolean active = true;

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
    }
}
