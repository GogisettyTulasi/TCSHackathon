package com.promowise.promotion;

import com.promowise.analytics.DemandEstimationService;
import com.promowise.dto.PromotionDtos.*;
import com.promowise.entity.CustomerSegment;
import com.promowise.entity.Inventory;
import com.promowise.entity.Product;
import com.promowise.recommendation.ProfitabilityCalculator;
import com.promowise.recommendation.ProfitabilityCalculator.ProfitMetrics;
import com.promowise.repository.InventoryRepository;
import com.promowise.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class SimulationService {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final DemandEstimationService demandEstimationService;
    private final ProfitabilityCalculator calculator;

    @Value("${promowise.min-profit-margin:12.0}")
    private double minProfitMarginPercent;

    public SimulationService(
        ProductRepository productRepository,
        InventoryRepository inventoryRepository,
        DemandEstimationService demandEstimationService,
        ProfitabilityCalculator calculator
    ) {
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.demandEstimationService = demandEstimationService;
        this.calculator = calculator;
    }

    public SimulationResponseDto simulate(SimulationRequestDto req) {
        Product product = productRepository.findById(req.getProductId())
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + req.getProductId()));
        CustomerSegment segment = parseSegment(req.getTargetSegment());
        String region = req.getRegion() != null && !req.getRegion().isBlank() ? req.getRegion() : "ALL";
        int durationDays = req.getCampaignDurationDays();

        int availableStock = resolveAvailableStock(product.getId(), region);

        // Compute current slider scenario
        int expectedDemand = demandEstimationService.estimatePromotionalDemand(
            product, segment, region, req.getDiscountPercentage(), durationDays);
        ProfitMetrics primary = calculator.calculate(
            product.getSellingPrice(), product.getUnitCost(),
            req.getDiscountPercentage(), expectedDemand, availableStock);

        int remaining = Math.max(0, availableStock - primary.achievableUnitsSold());
        int shortfall = Math.max(0, expectedDemand - availableStock);
        String stockoutRisk = computeStockoutRisk(availableStock, expectedDemand, remaining);
        boolean feasible = primary.unitProfit() > 0 && primary.profitMarginPercent() >= minProfitMarginPercent;

        // Compute standard 10%, 20%, 30% comparisons
        double[] comparisonDiscounts = {10.0, 20.0, 30.0};
        String[] labels = {"Conservative (10%)", "Recommended (20%)", "Aggressive (30%)"};

        // Find best feasible discount across 0..35% in 5% increments + 10/20/30
        double bestDiscount = findBestFeasibleDiscount(product, segment, region, durationDays, availableStock);

        List<SimulationComparisonDto> comparisons = new ArrayList<>();
        for (int i = 0; i < comparisonDiscounts.length; i++) {
            double disc = comparisonDiscounts[i];
            int compDemand = demandEstimationService.estimatePromotionalDemand(
                product, segment, region, disc, durationDays);
            ProfitMetrics compMetrics = calculator.calculate(
                product.getSellingPrice(), product.getUnitCost(), disc, compDemand, availableStock);
            int compRemaining = Math.max(0, availableStock - compMetrics.achievableUnitsSold());
            String compRisk = computeStockoutRisk(availableStock, compDemand, compRemaining);
            boolean compFeasible = compMetrics.unitProfit() > 0 && compMetrics.profitMarginPercent() >= minProfitMarginPercent;

            comparisons.add(new SimulationComparisonDto(
                labels[i],
                disc,
                compMetrics.discountedPrice(),
                compDemand,
                compMetrics.achievableUnitsSold(),
                compMetrics.expectedRevenue(),
                compMetrics.grossProfit(),
                compMetrics.profitMarginPercent(),
                compRemaining,
                compRisk,
                compFeasible,
                Math.abs(disc - bestDiscount) < 2.6
            ));
        }

        String note = buildSimulationNote(
            product, availableStock, expectedDemand, shortfall,
            primary, feasible, bestDiscount, req.getDiscountPercentage()
        );

        return new SimulationResponseDto(
            product.getId(),
            product.getName(),
            product.getCategory(),
            segment.name(),
            segment.getDisplayName(),
            region,
            ProfitabilityCalculator.round2(req.getDiscountPercentage()),
            durationDays,
            availableStock,
            product.getUnitCost(),
            product.getSellingPrice(),
            primary.discountedPrice(),
            expectedDemand,
            primary.achievableUnitsSold(),
            primary.expectedRevenue(),
            primary.unitProfit(),
            primary.grossProfit(),
            primary.profitMarginPercent(),
            remaining,
            stockoutRisk,
            shortfall,
            feasible,
            note,
            bestDiscount,
            comparisons
        );
    }

    public int resolveAvailableStock(Long productId, String region) {
        List<Inventory> rows = inventoryRepository.findByProductId(productId);
        return rows.stream()
            .filter(inv -> region == null || region.equalsIgnoreCase("ALL")
                || inv.getStore().getRegion().equalsIgnoreCase(region))
            .mapToInt(Inventory::getCurrentStock)
            .sum();
    }

    private double findBestFeasibleDiscount(
        Product product,
        CustomerSegment segment,
        String region,
        int durationDays,
        int availableStock
    ) {
        double bestDisc = 0.0;
        double bestProfit = -1.0;

        for (int d = 5; d <= 35; d += 5) {
            int demand = demandEstimationService.estimatePromotionalDemand(product, segment, region, d, durationDays);
            ProfitMetrics m = calculator.calculate(product.getSellingPrice(), product.getUnitCost(), d, demand, availableStock);
            boolean ok = m.unitProfit() > 0 && m.profitMarginPercent() >= minProfitMarginPercent;
            if (ok && demand <= availableStock * 1.15 && m.grossProfit() > bestProfit) {
                bestProfit = m.grossProfit();
                bestDisc = d;
            }
        }
        if (bestProfit < 0) {
            // Fall back to highest-profit feasible discount even if constrained by stock
            for (int d = 0; d <= 30; d += 5) {
                int demand = demandEstimationService.estimatePromotionalDemand(product, segment, region, d, durationDays);
                ProfitMetrics m = calculator.calculate(product.getSellingPrice(), product.getUnitCost(), d, demand, availableStock);
                if (m.unitProfit() > 0 && m.profitMarginPercent() >= minProfitMarginPercent && m.grossProfit() > bestProfit) {
                    bestProfit = m.grossProfit();
                    bestDisc = d;
                }
            }
        }
        return bestDisc;
    }

    private String computeStockoutRisk(int availableStock, int predictedDemand, int remaining) {
        if (availableStock <= 0) return "CRITICAL";
        if (predictedDemand > availableStock * 1.2) return "HIGH";
        if (predictedDemand > availableStock) return "MEDIUM";
        if (remaining < availableStock * 0.15) return "LOW";
        return "NONE";
    }

    private String buildSimulationNote(
        Product product,
        int availableStock,
        int expectedDemand,
        int shortfall,
        ProfitMetrics metrics,
        boolean feasible,
        double bestDiscount,
        double requestedDiscount
    ) {
        if (!feasible) {
            return String.format(
                "Profitability Warning: %.0f%% discount pushes unit profit to $%.2f (%.1f%% margin), below the %.1f%% minimum floor. " +
                "Best feasible discount for %s is %.0f%%.",
                requestedDiscount, metrics.unitProfit(), metrics.profitMarginPercent(), minProfitMarginPercent,
                product.getName(), bestDiscount
            );
        }
        if (availableStock == 0) {
            return "Out of Stock: 0 units available in selected region. Replenish inventory before launching any promotion.";
        }
        if (shortfall > 0) {
            return String.format(
                "Shortage Risk Detected: Predicted demand (%d units) exceeds available stock (%d units) by %d units. " +
                "Achievable sales are capped at %d units. Consider replenishing %d units or limiting reach (optimal discount: %.0f%%).",
                expectedDemand, availableStock, shortfall, metrics.achievableUnitsSold(), shortfall, bestDiscount
            );
        }
        return String.format(
            "Feasible & Aligned: %d units achievable out of %d available stock, yielding $%.2f gross profit (%.1f%% margin). " +
            "Best profit-aligned discount is %.0f%%.",
            metrics.achievableUnitsSold(), availableStock, metrics.grossProfit(), metrics.profitMarginPercent(), bestDiscount
        );
    }

    private CustomerSegment parseSegment(String raw) {
        try {
            return CustomerSegment.valueOf(raw.trim().toUpperCase());
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid customer segment: " + raw);
        }
    }
}
