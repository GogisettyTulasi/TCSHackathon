package com.promowise.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class PromotionDtos {

    private PromotionDtos() {}

    public record PromotionRecommendationDto(
        String id,
        String campaignName,
        Long productId,
        String productName,
        String sku,
        String category,
        Long storeId,
        String storeName,
        String targetSegment,
        String targetSegmentDisplay,
        String region,
        double recommendedDiscount,
        int campaignDurationDays,
        int availableStock,
        int estimatedDemand,
        int achievableUnitsSold,
        double sellingPrice,
        double discountedPrice,
        double unitCost,
        double unitProfit,
        double estimatedRevenue,
        double estimatedProfit,
        double profitMarginPercent,
        String riskLevel,
        String scenarioType,
        String actionType,
        String explanation,
        boolean feasible
    ) {}

    public static class SimulationRequestDto {
        @NotNull(message = "Product ID is required")
        private Long productId;

        @NotBlank(message = "Target segment is required")
        private String targetSegment;

        @NotBlank(message = "Region is required")
        private String region;

        @DecimalMin(value = "0.0", message = "Discount must be at least 0%")
        @DecimalMax(value = "80.0", message = "Discount cannot exceed 80%")
        private double discountPercentage;

        @Min(value = 1, message = "Duration must be at least 1 day")
        @Max(value = 90, message = "Duration cannot exceed 90 days")
        private int campaignDurationDays = 14;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }

        public String getTargetSegment() { return targetSegment; }
        public void setTargetSegment(String targetSegment) { this.targetSegment = targetSegment; }

        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }

        public double getDiscountPercentage() { return discountPercentage; }
        public void setDiscountPercentage(double discountPercentage) { this.discountPercentage = discountPercentage; }

        public int getCampaignDurationDays() { return campaignDurationDays; }
        public void setCampaignDurationDays(int campaignDurationDays) { this.campaignDurationDays = campaignDurationDays; }
    }

    public record SimulationComparisonDto(
        String label,
        double discountPercentage,
        double discountedPrice,
        int predictedDemand,
        int achievableUnitsSold,
        double expectedRevenue,
        double grossProfit,
        double profitMarginPercent,
        int remainingInventory,
        String stockoutRisk,
        boolean feasible,
        boolean recommended
    ) {}

    public record SimulationResponseDto(
        Long productId,
        String productName,
        String category,
        String targetSegment,
        String targetSegmentDisplay,
        String region,
        double discountPercentage,
        int campaignDurationDays,
        int availableStock,
        double unitCost,
        double sellingPrice,
        double discountedPrice,
        int expectedDemand,
        int achievableUnitsSold,
        double expectedRevenue,
        double unitProfit,
        double grossProfit,
        double profitMarginPercent,
        int remainingInventory,
        String stockoutRisk,
        int stockoutShortfall,
        boolean feasible,
        String recommendationNote,
        double bestFeasibleDiscount,
        List<SimulationComparisonDto> comparisons
    ) {}

    public record PromotionDto(
        Long id,
        String campaignName,
        Long productId,
        String productName,
        String category,
        String targetSegment,
        String targetSegmentDisplay,
        String region,
        double discountPercentage,
        LocalDate startDate,
        LocalDate endDate,
        int predictedDemand,
        int achievableUnits,
        double predictedRevenue,
        double predictedProfit,
        double profitMarginPercent,
        String riskLevel,
        String status,
        String explanation,
        String rejectionReason,
        Integer actualUnitsSold,
        Double actualRevenue,
        Double actualProfit,
        Double roiPercent,
        LocalDateTime createdAt
    ) {}

    public static class PromotionRequestDto {
        @NotBlank(message = "Campaign name is required")
        private String campaignName;

        @NotNull(message = "Product ID is required")
        private Long productId;

        @NotBlank(message = "Target segment is required")
        private String targetSegment;

        @NotBlank(message = "Region is required")
        private String region;

        @DecimalMin("0.0")
        @DecimalMax("80.0")
        private double discountPercentage;

        @NotNull(message = "Start date is required")
        private LocalDate startDate;

        @NotNull(message = "End date is required")
        private LocalDate endDate;

        private String status = "PENDING_APPROVAL";
        private String explanation;

        public String getCampaignName() { return campaignName; }
        public void setCampaignName(String campaignName) { this.campaignName = campaignName; }

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }

        public String getTargetSegment() { return targetSegment; }
        public void setTargetSegment(String targetSegment) { this.targetSegment = targetSegment; }

        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }

        public double getDiscountPercentage() { return discountPercentage; }
        public void setDiscountPercentage(double discountPercentage) { this.discountPercentage = discountPercentage; }

        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

        public LocalDate getEndDate() { return endDate; }
        public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
    }

    public static class RejectRequestDto {
        private String reason;
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
