package com.promowise.analytics;

import com.promowise.customer.CustomerSegmentationService;
import com.promowise.customer.CustomerService;
import com.promowise.dto.AnalyticsDtos.*;
import com.promowise.dto.CustomerDtos.CustomerSegmentSummaryDto;
import com.promowise.dto.InventoryDtos.InventoryAlertDto;
import com.promowise.dto.PromotionDtos.PromotionRecommendationDto;
import com.promowise.entity.*;
import com.promowise.inventory.InventoryService;
import com.promowise.recommendation.ProfitabilityCalculator;
import com.promowise.recommendation.PromotionRecommendationEngine;
import com.promowise.repository.*;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final TransactionRepository transactionRepository;
    private final PromotionRepository promotionRepository;
    private final InventoryService inventoryService;
    private final CustomerService customerService;
    private final CustomerSegmentationService segmentationService;
    private final PromotionRecommendationEngine recommendationEngine;
    private final ProductAffinityService productAffinityService;

    public AnalyticsService(
        CustomerRepository customerRepository,
        ProductRepository productRepository,
        InventoryRepository inventoryRepository,
        TransactionRepository transactionRepository,
        PromotionRepository promotionRepository,
        InventoryService inventoryService,
        CustomerService customerService,
        CustomerSegmentationService segmentationService,
        PromotionRecommendationEngine recommendationEngine,
        ProductAffinityService productAffinityService
    ) {
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.transactionRepository = transactionRepository;
        this.promotionRepository = promotionRepository;
        this.inventoryService = inventoryService;
        this.customerService = customerService;
        this.segmentationService = segmentationService;
        this.recommendationEngine = recommendationEngine;
        this.productAffinityService = productAffinityService;
    }

    public AnalyticsOverviewDto getOverview() {
        long totalCustomers = customerRepository.count();
        long totalProducts = productRepository.count();

        List<Promotion> promotions = promotionRepository.findAll();
        long activeCampaigns = promotions.stream()
            .filter(p -> p.getStatus() == CampaignStatus.ACTIVE || p.getStatus() == CampaignStatus.APPROVED)
            .count();
        long pendingCampaigns = promotions.stream()
            .filter(p -> p.getStatus() == CampaignStatus.PENDING_APPROVAL || p.getStatus() == CampaignStatus.DRAFT)
            .count();

        List<Inventory> inventories = inventoryRepository.findAll();
        long totalUnits = inventories.stream().mapToLong(Inventory::getCurrentStock).sum();
        long healthyCount = inventories.stream().filter(i -> i.getStockStatus() == StockStatus.HEALTHY).count();
        long lowCount = inventories.stream().filter(i -> i.getStockStatus() == StockStatus.LOW_STOCK).count();
        long overCount = inventories.stream().filter(i -> i.getStockStatus() == StockStatus.OVERSTOCKED).count();
        long outCount = inventories.stream().filter(i -> i.getStockStatus() == StockStatus.OUT_OF_STOCK).count();

        double healthScore = inventories.isEmpty() ? 100.0
            : ProfitabilityCalculator.round2((healthyCount * 100.0) / inventories.size());

        double historicalRevenue = ProfitabilityCalculator.round2(
            transactionRepository.findAllWithDetails().stream().mapToDouble(Transaction::getTotalAmount).sum()
        );

        List<PromotionRecommendationDto> recs = recommendationEngine.generateRecommendations(null, null, null);
        List<PromotionRecommendationDto> feasibleRecs = recs.stream().filter(PromotionRecommendationDto::feasible).toList();

        double projectedRevenue = ProfitabilityCalculator.round2(
            feasibleRecs.stream().limit(8).mapToDouble(PromotionRecommendationDto::estimatedRevenue).sum()
        );
        double projectedProfit = ProfitabilityCalculator.round2(
            feasibleRecs.stream().limit(8).mapToDouble(PromotionRecommendationDto::estimatedProfit).sum()
        );

        List<InventoryAlertDto> alerts = inventoryService.getInventoryAlerts();
        List<AiInsightDto> insights = buildAiInsights(recs, alerts, inventories);

        return new AnalyticsOverviewDto(
            totalCustomers,
            totalProducts,
            activeCampaigns,
            pendingCampaigns,
            totalUnits,
            healthyCount,
            lowCount,
            overCount,
            outCount,
            healthScore,
            historicalRevenue,
            projectedRevenue,
            projectedProfit,
            "Synthetic Retail Dataset (Auto-seeded RFM, Omnichannel Inventory & Sales Transactions)",
            insights,
            recs.stream().limit(5).toList(),
            alerts.stream().limit(6).toList()
        );
    }

    public SalesAnalyticsDto getSalesAnalytics() {
        List<Transaction> txns = transactionRepository.findAllWithDetails();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

        Map<YearMonth, List<Transaction>> byMonth = txns.stream()
            .collect(Collectors.groupingBy(t -> YearMonth.from(t.getTransactionDate())));

        List<MonthlySalesPointDto> monthlyTrend = byMonth.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(e -> {
                List<Transaction> list = e.getValue();
                double rev = ProfitabilityCalculator.round2(list.stream().mapToDouble(Transaction::getTotalAmount).sum());
                long orders = list.stream().map(Transaction::getOrderNumber).distinct().count();
                long units = list.stream().mapToLong(Transaction::getQuantity).sum();
                double avgDisc = ProfitabilityCalculator.round2(list.stream().mapToDouble(Transaction::getDiscountPercent).average().orElse(0.0));
                return new MonthlySalesPointDto(e.getKey().format(fmt), rev, orders, units, avgDisc);
            })
            .toList();

        Map<String, List<Transaction>> byCategory = txns.stream()
            .collect(Collectors.groupingBy(t -> t.getProduct().getCategory()));

        List<CategorySalesDto> categoryPerformance = byCategory.entrySet().stream()
            .map(e -> {
                double rev = ProfitabilityCalculator.round2(e.getValue().stream().mapToDouble(Transaction::getTotalAmount).sum());
                double cost = e.getValue().stream().mapToDouble(t -> t.getQuantity() * t.getProduct().getUnitCost()).sum();
                double profit = ProfitabilityCalculator.round2(rev - cost);
                long units = e.getValue().stream().mapToLong(Transaction::getQuantity).sum();
                double margin = rev > 0 ? ProfitabilityCalculator.round2((profit / rev) * 100.0) : 0.0;
                return new CategorySalesDto(e.getKey(), rev, units, profit, margin);
            })
            .sorted(Comparator.comparingDouble(CategorySalesDto::revenue).reversed())
            .toList();

        Map<String, List<Transaction>> byRegion = txns.stream()
            .collect(Collectors.groupingBy(t -> t.getStore().getRegion()));
        Map<String, Long> customersByRegion = customerRepository.findAll().stream()
            .collect(Collectors.groupingBy(Customer::getRegion, Collectors.counting()));

        List<RegionalSalesDto> regionalSales = byRegion.entrySet().stream()
            .map(e -> {
                double rev = ProfitabilityCalculator.round2(e.getValue().stream().mapToDouble(Transaction::getTotalAmount).sum());
                long orders = e.getValue().stream().map(Transaction::getOrderNumber).distinct().count();
                String topCat = e.getValue().stream()
                    .collect(Collectors.groupingBy(t -> t.getProduct().getCategory(),
                        Collectors.summingDouble(Transaction::getTotalAmount)))
                    .entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("General");
                return new RegionalSalesDto(e.getKey(), rev, orders, customersByRegion.getOrDefault(e.getKey(), 0L), topCat);
            })
            .sorted(Comparator.comparingDouble(RegionalSalesDto::revenue).reversed())
            .toList();

        List<ProductAffinityDto> affinities = productAffinityService.computeProductAffinities(8);

        return new SalesAnalyticsDto(monthlyTrend, categoryPerformance, regionalSales, affinities);
    }

    public InventoryAnalyticsDto getInventoryAnalytics() {
        List<Inventory> inventories = inventoryRepository.findAll();

        Map<String, Long> statusBreakdown = new LinkedHashMap<>();
        for (StockStatus s : StockStatus.values()) {
            long count = inventories.stream().filter(i -> i.getStockStatus() == s).count();
            statusBreakdown.put(s.name(), count);
        }

        Map<String, List<Inventory>> byCat = inventories.stream()
            .collect(Collectors.groupingBy(i -> i.getProduct().getCategory()));
        List<CategoryInventoryDto> categoryStock = byCat.entrySet().stream()
            .map(e -> {
                long units = e.getValue().stream().mapToLong(Inventory::getCurrentStock).sum();
                long demand = e.getValue().stream().mapToLong(Inventory::getEstimatedDemand).sum();
                double value = ProfitabilityCalculator.round2(e.getValue().stream()
                    .mapToDouble(i -> i.getCurrentStock() * i.getProduct().getUnitCost()).sum());
                long alerts = e.getValue().stream().filter(i -> i.getStockStatus() != StockStatus.HEALTHY).count();
                return new CategoryInventoryDto(e.getKey(), units, demand, value, alerts);
            })
            .sorted(Comparator.comparingDouble(CategoryInventoryDto::stockValue).reversed())
            .toList();

        Map<String, List<Inventory>> byRegion = inventories.stream()
            .collect(Collectors.groupingBy(i -> i.getStore().getRegion()));
        List<RegionalInventoryDto> regionalStock = byRegion.entrySet().stream()
            .map(e -> {
                long units = e.getValue().stream().mapToLong(Inventory::getCurrentStock).sum();
                long healthy = e.getValue().stream().filter(i -> i.getStockStatus() == StockStatus.HEALTHY).count();
                long alerts = e.getValue().stream().filter(i -> i.getStockStatus() != StockStatus.HEALTHY).count();
                double value = ProfitabilityCalculator.round2(e.getValue().stream()
                    .mapToDouble(i -> i.getCurrentStock() * i.getProduct().getUnitCost()).sum());
                return new RegionalInventoryDto(e.getKey(), units, healthy, alerts, value);
            })
            .toList();

        double totalStockValue = ProfitabilityCalculator.round2(inventories.stream()
            .mapToDouble(i -> i.getCurrentStock() * i.getProduct().getUnitCost()).sum());

        double atRiskRevenue = ProfitabilityCalculator.round2(inventories.stream()
            .filter(i -> i.getStockStatus() == StockStatus.LOW_STOCK || i.getStockStatus() == StockStatus.OUT_OF_STOCK)
            .mapToDouble(i -> Math.max(0, i.getEstimatedDemand() - i.getCurrentStock()) * i.getProduct().getSellingPrice())
            .sum());

        return new InventoryAnalyticsDto(statusBreakdown, categoryStock, regionalStock, totalStockValue, atRiskRevenue);
    }

    public CustomerAnalyticsDto getCustomerAnalytics() {
        List<CustomerSegmentSummaryDto> segments = customerService.getSegmentSummaries();
        List<Transaction> txns = transactionRepository.findAllWithDetails();
        long uniqueOrders = txns.stream().map(Transaction::getOrderNumber).distinct().count();
        double totalRev = txns.stream().mapToDouble(Transaction::getTotalAmount).sum();
        double avgOrderVal = uniqueOrders > 0 ? ProfitabilityCalculator.round2(totalRev / uniqueOrders) : 0.0;

        List<Customer> customers = customerRepository.findAll();
        long repeatCount = customers.stream().filter(c -> c.getFrequency() >= 2).count();
        double repeatRate = customers.isEmpty() ? 0.0 : ProfitabilityCalculator.round2((repeatCount * 100.0) / customers.size());

        return new CustomerAnalyticsDto(
            segments,
            segmentationService.getLastClusteringMethod(),
            txns.size(),
            avgOrderVal,
            repeatRate
        );
    }

    private List<AiInsightDto> buildAiInsights(
        List<PromotionRecommendationDto> recs,
        List<InventoryAlertDto> alerts,
        List<Inventory> inventories
    ) {
        List<AiInsightDto> insights = new ArrayList<>();

        long overstockedCount = inventories.stream().filter(i -> i.getStockStatus() == StockStatus.OVERSTOCKED).count();
        long lowOrOutCount = inventories.stream()
            .filter(i -> i.getStockStatus() == StockStatus.LOW_STOCK || i.getStockStatus() == StockStatus.OUT_OF_STOCK)
            .count();

        recs.stream()
            .filter(r -> r.scenarioType().equals("SCENARIO_B_OVERSTOCK_CLEARANCE") && r.feasible())
            .findFirst()
            .ifPresent(r -> insights.add(new AiInsightDto(
                "INS-1",
                "Overstock Clearance Opportunity",
                "Inventory Alignment",
                "POSITIVE",
                String.format("%s in %s has %d excess units. A %.0f%% discount targeting %s unlocks $%.2f profit.",
                    r.productName(), r.region(), r.availableStock(), r.recommendedDiscount(), r.targetSegmentDisplay(), r.estimatedProfit()),
                "Launch recommended clearance campaign"
            )));

        if (lowOrOutCount > 0) {
            alerts.stream().findFirst().ifPresent(a -> insights.add(new AiInsightDto(
                "INS-2",
                "Stockout Prevention Guardrail",
                "Risk Mitigation",
                "WARNING",
                String.format("%d store SKUs face shortage risk (e.g., %s at %s with %d units vs %d demand). Aggressive discounting suppressed.",
                    lowOrOutCount, a.productName(), a.storeName(), a.currentStock(), a.estimatedDemand()),
                "Replenish +" + a.suggestedReorderQty() + " units before promoting"
            )));
        }

        recs.stream()
            .filter(r -> r.scenarioType().equals("SCENARIO_D_MARGIN_PROTECTED"))
            .findFirst()
            .ifPresent(r -> insights.add(new AiInsightDto(
                "INS-3",
                "Margin Protection Enforced",
                "Profitability",
                "INFO",
                String.format("%s failed minimum 12%% margin guard under a 15%% discount. Engine preserved unit economics.", r.productName()),
                "Use high-margin bundle offers instead of price cuts"
            )));

        if (overstockedCount > 0 && insights.size() < 4) {
            insights.add(new AiInsightDto(
                "INS-4",
                "Segment-Inventory Synchronization",
                "AI Decision Engine",
                "POSITIVE",
                String.format("%d overstocked SKUs matched to Discount-Sensitive and Affinity segments using %s.",
                    overstockedCount, segmentationService.getLastClusteringMethod()),
                "Review AI Promotion Engine queue"
            ));
        }
        return insights;
    }
}
