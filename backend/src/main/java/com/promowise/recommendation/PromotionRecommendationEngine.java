package com.promowise.recommendation;

import com.promowise.analytics.DemandEstimationService;
import com.promowise.dto.PromotionDtos.PromotionRecommendationDto;
import com.promowise.entity.*;
import com.promowise.recommendation.ProfitabilityCalculator.ProfitMetrics;
import com.promowise.repository.CustomerRepository;
import com.promowise.repository.InventoryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PromotionRecommendationEngine {

    private final InventoryRepository inventoryRepository;
    private final CustomerRepository customerRepository;
    private final DemandEstimationService demandEstimationService;
    private final ProfitabilityCalculator calculator;

    @Value("${promowise.min-profit-margin:12.0}")
    private double minProfitMarginPercent;

    @Value("${promowise.default-campaign-days:14}")
    private int defaultCampaignDays;

    public PromotionRecommendationEngine(
        InventoryRepository inventoryRepository,
        CustomerRepository customerRepository,
        DemandEstimationService demandEstimationService,
        ProfitabilityCalculator calculator
    ) {
        this.inventoryRepository = inventoryRepository;
        this.customerRepository = customerRepository;
        this.demandEstimationService = demandEstimationService;
        this.calculator = calculator;
    }

    public List<PromotionRecommendationDto> generateRecommendations(
        String regionFilter,
        String segmentFilter,
        String scenarioFilter
    ) {
        List<Inventory> inventories = inventoryRepository.findAll();
        List<Customer> customers = customerRepository.findAll();

        Map<CustomerSegment, List<Customer>> bySegment = customers.stream()
            .collect(Collectors.groupingBy(Customer::getSegment));

        List<PromotionRecommendationDto> recommendations = new ArrayList<>();

        for (Inventory inv : inventories) {
            Product product = inv.getProduct();
            Store store = inv.getStore();
            String region = store.getRegion();

            if (regionFilter != null && !regionFilter.isBlank() && !regionFilter.equalsIgnoreCase("ALL")
                && !region.equalsIgnoreCase(regionFilter)) {
                continue;
            }

            // Pick best matching segment for this product category + region + inventory state
            CustomerSegment targetSegment = selectBestSegment(inv, bySegment);
            if (segmentFilter != null && !segmentFilter.isBlank() && !segmentFilter.equalsIgnoreCase("ALL")
                && !targetSegment.name().equalsIgnoreCase(segmentFilter)) {
                try {
                    targetSegment = CustomerSegment.valueOf(segmentFilter.toUpperCase());
                } catch (IllegalArgumentException ignored) {}
            }

            PromotionRecommendationDto rec = evaluateInventoryItem(inv, targetSegment);
            if (scenarioFilter != null && !scenarioFilter.isBlank() && !scenarioFilter.equalsIgnoreCase("ALL")
                && !rec.scenarioType().equalsIgnoreCase(scenarioFilter)) {
                continue;
            }
            recommendations.add(rec);
        }

        // Prioritize actionable and high-impact recommendations
        recommendations.sort(Comparator
            .comparing((PromotionRecommendationDto r) -> priorityWeight(r.scenarioType()))
            .thenComparing(Comparator.comparingDouble(PromotionRecommendationDto::estimatedProfit).reversed()));

        return recommendations;
    }

    private PromotionRecommendationDto evaluateInventoryItem(Inventory inv, CustomerSegment targetSegment) {
        Product product = inv.getProduct();
        Store store = inv.getStore();
        String region = store.getRegion();
        int availableStock = inv.getCurrentStock();
        int baseDemand = inv.getEstimatedDemand();
        double baseMargin = product.getProfitMarginPercent();

        String scenarioType;
        String actionType;
        String riskLevel;
        double proposedDiscount;
        int durationDays = defaultCampaignDays;
        boolean feasible;
        String campaignName;
        String explanation;

        // Scenario D: Low profit margin -> protect margin, reject aggressive discounts
        if (baseMargin < minProfitMarginPercent + 6.0) {
            proposedDiscount = 15.0; // Evaluate standard 15% promo against floor
            int estDemand = demandEstimationService.estimatePromotionalDemand(
                product, targetSegment, region, proposedDiscount, durationDays);
            ProfitMetrics metrics = calculator.calculate(
                product.getSellingPrice(), product.getUnitCost(), proposedDiscount, estDemand, availableStock);

            if (metrics.profitMarginPercent() < minProfitMarginPercent || metrics.unitProfit() <= 0) {
                scenarioType = "SCENARIO_D_MARGIN_PROTECTED";
                actionType = "REJECT_DISCOUNT";
                riskLevel = "REJECTED";
                feasible = false;
                campaignName = product.getName() + " Margin Guard (" + region + ")";
                explanation = String.format(
                    "Scenario D (Low Margin Protection): Base margin is %.1f%% (Cost $%.2f, Price $%.2f). " +
                    "A %.0f%% discount lowers discounted price to $%.2f and drops margin to %.1f%%, violating the %.1f%% minimum profit constraint. " +
                    "Recommendation: Reject discount and bundle with higher-margin affinity products instead.",
                    baseMargin, product.getUnitCost(), product.getSellingPrice(),
                    proposedDiscount, metrics.discountedPrice(), metrics.profitMarginPercent(), minProfitMarginPercent
                );
                return buildDto(inv, targetSegment, proposedDiscount, durationDays, metrics,
                    riskLevel, scenarioType, actionType, campaignName, explanation, feasible);
            }
        }

        // Scenario A: High demand + low inventory / out of stock -> avoid aggressive promotion & suggest replenishment
        if (inv.getStockStatus() == StockStatus.OUT_OF_STOCK || inv.getStockStatus() == StockStatus.LOW_STOCK
            || (baseDemand > availableStock * 1.15)) {
            proposedDiscount = 0.0;
            int estDemand = demandEstimationService.estimatePromotionalDemand(
                product, targetSegment, region, proposedDiscount, durationDays);
            ProfitMetrics metrics = calculator.calculate(
                product.getSellingPrice(), product.getUnitCost(), proposedDiscount, estDemand, availableStock);

            scenarioType = "SCENARIO_A_SHORTAGE_AVOIDANCE";
            actionType = "REPLENISH_FIRST";
            riskLevel = "HIGH";
            feasible = false;
            int shortfall = Math.max(0, estDemand - availableStock);
            int reorderQty = Math.max(20, (int) Math.round(baseDemand * 1.5) - availableStock);
            campaignName = "Hold Promo & Restock: " + product.getName() + " (" + region + ")";
            explanation = String.format(
                "Scenario A (Shortage Risk Detected): Available stock in %s is %d units against %d estimated demand " +
                "(projected %d-unit shortfall). Avoid aggressive promotion to prevent immediate stockout; " +
                "replenish +%d units before targeting %s.",
                store.getName(), availableStock, estDemand, shortfall, reorderQty, targetSegment.getDisplayName()
            );
            return buildDto(inv, targetSegment, proposedDiscount, durationDays, metrics,
                riskLevel, scenarioType, actionType, campaignName, explanation, feasible);
        }

        // Scenario B: Low demand + excess inventory + healthy margin -> targeted discount clearance
        if (inv.getStockStatus() == StockStatus.OVERSTOCKED) {
            double maxSafeDiscount = computeMaxSafeDiscount(product);
            proposedDiscount = Math.min(25.0, Math.max(15.0, Math.floor(maxSafeDiscount)));
            if (targetSegment == CustomerSegment.DISCOUNT_SENSITIVE || targetSegment == CustomerSegment.INACTIVE) {
                proposedDiscount = Math.min(28.0, Math.max(proposedDiscount, 20.0));
            }
            proposedDiscount = Math.min(proposedDiscount, maxSafeDiscount);
            durationDays = 21;

            int estDemand = demandEstimationService.estimatePromotionalDemand(
                product, targetSegment, region, proposedDiscount, durationDays);
            ProfitMetrics metrics = calculator.calculate(
                product.getSellingPrice(), product.getUnitCost(), proposedDiscount, estDemand, availableStock);

            scenarioType = "SCENARIO_B_OVERSTOCK_CLEARANCE";
            actionType = "LAUNCH_PROMOTION";
            riskLevel = metrics.profitMarginPercent() >= minProfitMarginPercent + 5 ? "LOW" : "MEDIUM";
            feasible = metrics.unitProfit() > 0 && metrics.profitMarginPercent() >= minProfitMarginPercent;
            campaignName = String.format("%s Clearance Surge - %s", product.getName(), region);
            explanation = String.format(
                "Scenario B (Excess Stock Clearance): %s holds %d units vs %d monthly demand (Overstocked) with healthy %.1f%% base margin. " +
                "A %.0f%% discount targeting %s lifts %d-day demand to %d units (all %d achievable from stock), " +
                "generating $%.2f revenue and $%.2f gross profit at %.1f%% margin.",
                store.getName(), availableStock, baseDemand, baseMargin,
                proposedDiscount, targetSegment.getDisplayName(), durationDays,
                metrics.predictedDemand(), metrics.achievableUnitsSold(),
                metrics.expectedRevenue(), metrics.grossProfit(), metrics.profitMarginPercent()
            );
            return buildDto(inv, targetSegment, proposedDiscount, durationDays, metrics,
                riskLevel, scenarioType, actionType, campaignName, explanation, feasible);
        }

        // Scenario E vs Scenario C: Healthy stock & healthy margin
        double maxSafeDiscount = computeMaxSafeDiscount(product);
        boolean highDemandHealthy = baseDemand >= availableStock * 0.55;

        if (highDemandHealthy) {
            // Scenario C: High demand + sufficient stock + healthy margin -> limited promotion
            proposedDiscount = Math.min(12.0, Math.max(8.0, Math.floor(maxSafeDiscount)));
            durationDays = 10;
            int estDemand = demandEstimationService.estimatePromotionalDemand(
                product, targetSegment, region, proposedDiscount, durationDays);
            ProfitMetrics metrics = calculator.calculate(
                product.getSellingPrice(), product.getUnitCost(), proposedDiscount, estDemand, availableStock);

            scenarioType = "SCENARIO_C_BALANCED_GROWTH";
            actionType = "LIMITED_PROMOTION";
            riskLevel = metrics.predictedDemand() > availableStock * 0.85 ? "MEDIUM" : "LOW";
            feasible = metrics.unitProfit() > 0 && metrics.profitMarginPercent() >= minProfitMarginPercent;
            campaignName = String.format("%s Limited Boost (%s)", product.getName(), region);
            explanation = String.format(
                "Scenario C (Controlled High-Demand Promo): Strong demand (%d units/mo) backed by %d units in %s and %.1f%% margin. " +
                "Recommend a limited %d-day %.0f%% promotion for %s yielding %d achievable units, $%.2f profit, and %d remaining buffer units.",
                baseDemand, availableStock, store.getName(), baseMargin,
                durationDays, proposedDiscount, targetSegment.getDisplayName(),
                metrics.achievableUnitsSold(), metrics.grossProfit(),
                Math.max(0, availableStock - metrics.achievableUnitsSold())
            );
            return buildDto(inv, targetSegment, proposedDiscount, durationDays, metrics,
                riskLevel, scenarioType, actionType, campaignName, explanation, feasible);
        }

        // Scenario E: Category affinity targeted promotion
        proposedDiscount = Math.min(18.0, Math.max(12.0, Math.floor(maxSafeDiscount)));
        durationDays = 14;
        int estDemand = demandEstimationService.estimatePromotionalDemand(
            product, targetSegment, region, proposedDiscount, durationDays);
        ProfitMetrics metrics = calculator.calculate(
            product.getSellingPrice(), product.getUnitCost(), proposedDiscount, estDemand, availableStock);

        scenarioType = "SCENARIO_E_AFFINITY_TARGETED";
        actionType = "LAUNCH_PROMOTION";
        riskLevel = "LOW";
        feasible = metrics.unitProfit() > 0 && metrics.profitMarginPercent() >= minProfitMarginPercent;
        campaignName = String.format("%s %s Affinity Offer", product.getCategory(), targetSegment.getDisplayName());
        explanation = String.format(
            "Scenario E (Category Affinity Match): %s in %s show strong affinity for %s. " +
            "With %d units available at %s, a %.0f%% personalized discount converts %d achievable units " +
            "for $%.2f revenue and $%.2f profit (%.1f%% margin).",
            targetSegment.getDisplayName(), region, product.getCategory(),
            availableStock, store.getName(), proposedDiscount,
            metrics.achievableUnitsSold(), metrics.expectedRevenue(),
            metrics.grossProfit(), metrics.profitMarginPercent()
        );
        return buildDto(inv, targetSegment, proposedDiscount, durationDays, metrics,
            riskLevel, scenarioType, actionType, campaignName, explanation, feasible);
    }

    private CustomerSegment selectBestSegment(Inventory inv, Map<CustomerSegment, List<Customer>> bySegment) {
        String category = inv.getProduct().getCategory().toLowerCase();
        String region = inv.getStore().getRegion();

        if (inv.getStockStatus() == StockStatus.OVERSTOCKED) {
            return CustomerSegment.DISCOUNT_SENSITIVE;
        }

        // Find segment with highest regional category affinity
        CustomerSegment best = CustomerSegment.LOYAL;
        double bestScore = -1.0;

        for (CustomerSegment seg : CustomerSegment.values()) {
            List<Customer> group = bySegment.getOrDefault(seg, List.of());
            if (group.isEmpty()) continue;

            long regionAffinity = group.stream()
                .filter(c -> c.getRegion().equalsIgnoreCase(region))
                .filter(c -> c.getPreferredCategories() != null
                    && c.getPreferredCategories().toLowerCase().contains(category))
                .count();

            double score = regionAffinity * 2.0 + (seg == CustomerSegment.LOYAL || seg == CustomerSegment.POTENTIAL_LOYAL ? 1.5 : 0.5);
            if (score > bestScore) {
                bestScore = score;
                best = seg;
            }
        }
        return best;
    }

    private double computeMaxSafeDiscount(Product product) {
        // Ensure (discountedPrice - unitCost) / discountedPrice >= minMargin/100
        // => discountedPrice >= unitCost / (1 - minMargin/100)
        double minSellingPrice = product.getUnitCost() / (1.0 - (minProfitMarginPercent / 100.0));
        if (product.getSellingPrice() <= minSellingPrice) return 0.0;
        double maxPct = (1.0 - (minSellingPrice / product.getSellingPrice())) * 100.0;
        return Math.max(0.0, Math.min(35.0, maxPct));
    }

    private PromotionRecommendationDto buildDto(
        Inventory inv,
        CustomerSegment segment,
        double discount,
        int durationDays,
        ProfitMetrics metrics,
        String riskLevel,
        String scenarioType,
        String actionType,
        String campaignName,
        String explanation,
        boolean feasible
    ) {
        Product p = inv.getProduct();
        Store s = inv.getStore();
        return new PromotionRecommendationDto(
            "REC-" + inv.getId() + "-" + p.getId(),
            campaignName,
            p.getId(),
            p.getName(),
            p.getSku(),
            p.getCategory(),
            s.getId(),
            s.getName(),
            segment.name(),
            segment.getDisplayName(),
            s.getRegion(),
            ProfitabilityCalculator.round2(discount),
            durationDays,
            inv.getCurrentStock(),
            metrics.predictedDemand(),
            metrics.achievableUnitsSold(),
            p.getSellingPrice(),
            metrics.discountedPrice(),
            p.getUnitCost(),
            metrics.unitProfit(),
            metrics.expectedRevenue(),
            metrics.grossProfit(),
            metrics.profitMarginPercent(),
            riskLevel,
            scenarioType,
            actionType,
            explanation,
            feasible
        );
    }

    private int priorityWeight(String scenario) {
        return switch (scenario) {
            case "SCENARIO_B_OVERSTOCK_CLEARANCE" -> 1;
            case "SCENARIO_A_SHORTAGE_AVOIDANCE" -> 2;
            case "SCENARIO_C_BALANCED_GROWTH" -> 3;
            case "SCENARIO_E_AFFINITY_TARGETED" -> 4;
            case "SCENARIO_D_MARGIN_PROTECTED" -> 5;
            default -> 6;
        };
    }
}
