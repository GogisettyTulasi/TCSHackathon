package com.promowise.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "campaign_performance")
public class CampaignPerformance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "promotion_id", nullable = false, unique = true)
    private Promotion promotion;

    private int actualUnitsSold;
    private double actualRevenue;
    private double actualProfit;
    private double conversionRate;
    private double roiPercent;
    private LocalDate recordedDate;

    public CampaignPerformance() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Promotion getPromotion() { return promotion; }
    public void setPromotion(Promotion promotion) { this.promotion = promotion; }

    public int getActualUnitsSold() { return actualUnitsSold; }
    public void setActualUnitsSold(int actualUnitsSold) { this.actualUnitsSold = actualUnitsSold; }

    public double getActualRevenue() { return actualRevenue; }
    public void setActualRevenue(double actualRevenue) { this.actualRevenue = actualRevenue; }

    public double getActualProfit() { return actualProfit; }
    public void setActualProfit(double actualProfit) { this.actualProfit = actualProfit; }

    public double getConversionRate() { return conversionRate; }
    public void setConversionRate(double conversionRate) { this.conversionRate = conversionRate; }

    public double getRoiPercent() { return roiPercent; }
    public void setRoiPercent(double roiPercent) { this.roiPercent = roiPercent; }

    public LocalDate getRecordedDate() { return recordedDate; }
    public void setRecordedDate(LocalDate recordedDate) { this.recordedDate = recordedDate; }
}
