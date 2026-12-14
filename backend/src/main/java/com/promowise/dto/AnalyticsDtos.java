package com.promowise.dto;

import java.util.List;
import java.util.Map;

public final class AnalyticsDtos {

    private AnalyticsDtos() {}

    public record AiInsightDto(
        String id,
        String title,
        String category,
        String severity,
        String summary,
        String actionHint
    ) {}

    public record AnalyticsOverviewDto(
        long totalCustomers,
        long totalProducts,
        long activeCampaigns,
        long pendingCampaigns,
        long totalInventoryUnits,
        long healthyStockCount,
        long lowStockCount,
        long overstockedCount,
        long outOfStockCount,
        double inventoryHealthScore,
        double totalHistoricalRevenue,
        double projectedPromoRevenue,
        double projectedPromoProfit,
        String syntheticDataNotice,
        List<AiInsightDto> aiBusinessInsights,
        List<PromotionDtos.PromotionRecommendationDto> topRecommendations,
        List<InventoryDtos.InventoryAlertDto> topAlerts
    ) {}

    public record MonthlySalesPointDto(
        String month,
        double revenue,
        long orders,
        long unitsSold,
        double averageDiscount
    ) {}

    public record CategorySalesDto(
        String category,
        double revenue,
        long unitsSold,
        double profit,
        double marginPercent
    ) {}

    public record RegionalSalesDto(
        String region,
        double revenue,
        long orders,
        long customers,
        String topCategory
    ) {}

    public record ProductAffinityDto(
        String primaryProduct,
        String affinitiveProduct,
        long coOccurrenceCount,
        double affinityScore
    ) {}

    public record SalesAnalyticsDto(
        List<MonthlySalesPointDto> monthlyTrend,
        List<CategorySalesDto> categoryPerformance,
        List<RegionalSalesDto> regionalSales,
        List<ProductAffinityDto> productAffinity
    ) {}

    public record CategoryInventoryDto(
        String category,
        long totalUnits,
        long estimatedDemand,
        double stockValue,
        long alertCount
    ) {}

    public record RegionalInventoryDto(
        String region,
        long totalUnits,
        long healthyCount,
        long alertCount,
        double stockValue
    ) {}

    public record InventoryAnalyticsDto(
        Map<String, Long> statusBreakdown,
        List<CategoryInventoryDto> categoryStock,
        List<RegionalInventoryDto> regionalStock,
        double totalStockValue,
        double atRiskRevenue
    ) {}

    public record CustomerAnalyticsDto(
        List<CustomerDtos.CustomerSegmentSummaryDto> segments,
        String clusteringMethod,
        long totalTransactions,
        double averageOrderValue,
        double repeatPurchaseRate
    ) {}
}
