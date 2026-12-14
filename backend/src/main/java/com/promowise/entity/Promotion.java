package com.promowise.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "promotions")
public class Promotion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String campaignName;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CustomerSegment targetSegment;

    @NotBlank
    @Column(nullable = false)
    private String region;

    @DecimalMin("0.0")
    @DecimalMax("80.0")
    private double discountPercentage;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;

    private int predictedDemand;
    private int achievableUnits;
    private double predictedRevenue;
    private double predictedProfit;
    private double profitMarginPercent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RiskLevel riskLevel = RiskLevel.LOW;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CampaignStatus status = CampaignStatus.DRAFT;

    @Column(length = 1200)
    private String explanation;

    @Column(length = 500)
    private String rejectionReason;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Promotion() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCampaignName() { return campaignName; }
    public void setCampaignName(String campaignName) { this.campaignName = campaignName; }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }

    public CustomerSegment getTargetSegment() { return targetSegment; }
    public void setTargetSegment(CustomerSegment targetSegment) { this.targetSegment = targetSegment; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public double getDiscountPercentage() { return discountPercentage; }
    public void setDiscountPercentage(double discountPercentage) { this.discountPercentage = discountPercentage; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public int getPredictedDemand() { return predictedDemand; }
    public void setPredictedDemand(int predictedDemand) { this.predictedDemand = predictedDemand; }

    public int getAchievableUnits() { return achievableUnits; }
    public void setAchievableUnits(int achievableUnits) { this.achievableUnits = achievableUnits; }

    public double getPredictedRevenue() { return predictedRevenue; }
    public void setPredictedRevenue(double predictedRevenue) { this.predictedRevenue = predictedRevenue; }

    public double getPredictedProfit() { return predictedProfit; }
    public void setPredictedProfit(double predictedProfit) { this.predictedProfit = predictedProfit; }

    public double getProfitMarginPercent() { return profitMarginPercent; }
    public void setProfitMarginPercent(double profitMarginPercent) { this.profitMarginPercent = profitMarginPercent; }

    public RiskLevel getRiskLevel() { return riskLevel; }
    public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }

    public CampaignStatus getStatus() { return status; }
    public void setStatus(CampaignStatus status) { this.status = status; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
