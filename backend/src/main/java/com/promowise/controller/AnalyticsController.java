package com.promowise.controller;

import com.promowise.analytics.AnalyticsService;
import com.promowise.dto.AnalyticsDtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Business Intelligence Analytics", description = "Executive overview, sales trends, inventory health, and customer analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/overview")
    @Operation(summary = "Executive dashboard KPIs, alerts, insights, and top recommendations")
    public AnalyticsOverviewDto getOverview() {
        return analyticsService.getOverview();
    }

    @GetMapping("/sales")
    @Operation(summary = "Monthly sales trend, category & regional performance, and product affinity")
    public SalesAnalyticsDto getSalesAnalytics() {
        return analyticsService.getSalesAnalytics();
    }

    @GetMapping("/inventory")
    @Operation(summary = "Inventory health breakdown by status, category, and region")
    public InventoryAnalyticsDto getInventoryAnalytics() {
        return analyticsService.getInventoryAnalytics();
    }

    @GetMapping("/customers")
    @Operation(summary = "Customer segmentation analytics and clustering metadata")
    public CustomerAnalyticsDto getCustomerAnalytics() {
        return analyticsService.getCustomerAnalytics();
    }
}
