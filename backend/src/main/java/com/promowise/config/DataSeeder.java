package com.promowise.config;

import com.promowise.customer.CustomerSegmentationService;
import com.promowise.entity.*;
import com.promowise.inventory.InventoryService;
import com.promowise.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class DataSeeder implements CommandLineRunner {

    private final StoreRepository storeRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final TransactionRepository transactionRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final PromotionRepository promotionRepository;
    private final CampaignPerformanceRepository performanceRepository;
    private final CustomerSegmentationService segmentationService;
    private final InventoryService inventoryService;

    public DataSeeder(
        StoreRepository storeRepository,
        ProductRepository productRepository,
        CustomerRepository customerRepository,
        TransactionRepository transactionRepository,
        InventoryRepository inventoryRepository,
        InventoryTransactionRepository inventoryTransactionRepository,
        PromotionRepository promotionRepository,
        CampaignPerformanceRepository performanceRepository,
        CustomerSegmentationService segmentationService,
        InventoryService inventoryService
    ) {
        this.storeRepository = storeRepository;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.promotionRepository = promotionRepository;
        this.performanceRepository = performanceRepository;
        this.segmentationService = segmentationService;
        this.inventoryService = inventoryService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (customerRepository.count() > 0) {
            return;
        }

        List<Store> stores = seedStores();
        List<Product> products = seedProducts();
        List<Customer> customers = seedCustomers();
        seedTransactions(customers, products, stores);

        // Compute real RFM + Smile K-Means segments from seeded transactions
        segmentationService.recalculateAllCustomerSegments();

        // Seed inventory across stores with intentional Healthy, Low Stock, Overstocked, and Out of Stock scenarios
        seedInventory(products, stores);
        inventoryService.recalculateAllInventoryStatuses();

        // Seed sample campaigns across all lifecycle statuses
        seedPromotions(products);
    }

    private List<Store> seedStores() {
        return storeRepository.saveAll(List.of(
            new Store("STR-N1", "North Hub - Chicago", "North", "Chicago", "FLAGSHIP"),
            new Store("STR-S1", "South Plaza - Austin", "South", "Austin", "OMNICHANNEL"),
            new Store("STR-E1", "East Metro - New York", "East", "New York", "FLAGSHIP"),
            new Store("STR-W1", "West Coast - San Francisco", "West", "San Francisco", "OMNICHANNEL")
        ));
    }

    private List<Product> seedProducts() {
        List<Product> items = List.of(
            makeProduct("ELEC-101", "AeroSound Noise-Canceling Headphones", "Electronics", "SonicPulse", 78.0, 179.0, 95, "Flagship wireless ANC headphones with 40h battery"),
            makeProduct("ELEC-102", "SmartSync Fitness Smartwatch", "Electronics", "PulseTech", 92.0, 219.0, 80, "AMOLED health & workout tracker"),
            makeProduct("ELEC-103", "UltraCharge 65W GaN Hub", "Electronics", "VoltEdge", 28.0, 34.0, 110, "Compact multi-port USB-C charger (low margin staple)"),
            makeProduct("APRL-201", "Merino All-Weather Jacket", "Apparel", "NordTrail", 48.0, 145.0, 70, "Breathable merino wool commuter jacket"),
            makeProduct("APRL-202", "FlexWeave Performance Sneakers", "Apparel", "StrideLab", 42.0, 125.0, 90, "Lightweight cushioned running shoes"),
            makeProduct("APRL-203", "Organic Cotton Essentials Tee", "Apparel", "PureThread", 18.0, 22.0, 130, "Everyday basic tee (tight margin SKU)"),
            makeProduct("HOME-301", "Lumina Smart Air Purifier", "Home & Living", "PureAir", 65.0, 169.0, 65, "HEPA-13 room air purifier with app control"),
            makeProduct("HOME-302", "Artisan Ceramic Espresso Set", "Home & Living", "BrewCraft", 24.0, 78.0, 55, "6-piece stoneware espresso cups & tray"),
            makeProduct("FITN-401", "ProGrip Smart Yoga Mat", "Fitness & Wellness", "ZenCore", 22.0, 68.0, 85, "Non-slip eco-rubber alignment mat"),
            makeProduct("FITN-402", "HydroPulse Recovery Massage Gun", "Fitness & Wellness", "AeroFlex", 54.0, 149.0, 60, "Deep-tissue percussion massager"),
            makeProduct("BEAU-501", "BotaniGlow Vitamin C Serum", "Beauty & Care", "Verdant", 14.0, 54.0, 100, "High-margin antioxidant brightening serum"),
            makeProduct("BEAU-502", "SilkMist Hydrating Night Cream", "Beauty & Care", "Verdant", 16.0, 58.0, 75, "Restorative ceramide overnight moisturizer")
        );
        return productRepository.saveAll(items);
    }

    private Product makeProduct(String sku, String name, String cat, String brand, double cost, double price, int demand, String desc) {
        Product p = new Product();
        p.setSku(sku);
        p.setName(name);
        p.setCategory(cat);
        p.setBrand(brand);
        p.setUnitCost(cost);
        p.setSellingPrice(price);
        p.setBaseMonthlyDemand(demand);
        p.setDescription(desc);
        p.setActive(true);
        return p;
    }

    private List<Customer> seedCustomers() {
        String[] firstNames = {"Ava", "Liam", "Sophia", "Noah", "Maya", "Ethan", "Olivia", "Lucas", "Chloe", "Mason", "Zoe", "Arjun", "Elena", "Daniel", "Nora", "Kabir", "Hannah", "Leo"};
        String[] lastNames = {"Patel", "Chen", "Miller", "Brooks", "Gomez", "Kim", "Walker", "Nair", "Foster", "Reed", "Diaz", "Shah", "Carter", "Rivera", "Hayes", "Singh", "Cooper", "Bennett"};
        String[] regions = {"North", "South", "East", "West"};

        List<Customer> customers = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            Customer c = new Customer();
            c.setName(firstNames[i % firstNames.length] + " " + lastNames[(i * 3) % lastNames.length]);
            c.setEmail("customer" + (i + 1) + "@synthetic-retail.demo");
            c.setRegion(regions[i % regions.length]);
            c.setSyntheticData(true);
            customers.add(c);
        }
        return customerRepository.saveAll(customers);
    }

    private void seedTransactions(List<Customer> customers, List<Product> products, List<Store> stores) {
        Random rnd = new Random(42L);
        List<Transaction> txns = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        int orderSeq = 1000;

        // Partition 36 customers into 6 distinct realistic behavioral cohorts (6 each)
        for (int idx = 0; idx < customers.size(); idx++) {
            Customer customer = customers.get(idx);
            Store homeStore = stores.stream()
                .filter(s -> s.getRegion().equalsIgnoreCase(customer.getRegion()))
                .findFirst().orElse(stores.get(0));

            int cohort = idx % 6;
            int orderCount;
            int minDaysAgo;
            int maxDaysAgo;
            double discProb;
            double maxDisc;
            int qtyMax;

            switch (cohort) {
                case 0 -> { // LOYAL: frequent, recent, moderate discount
                    orderCount = 9 + rnd.nextInt(3);
                    minDaysAgo = 2; maxDaysAgo = 150;
                    discProb = 0.25; maxDisc = 12.0; qtyMax = 2;
                }
                case 1 -> { // HIGH_VALUE: high spend, low discount sensitivity
                    orderCount = 7 + rnd.nextInt(3);
                    minDaysAgo = 4; maxDaysAgo = 140;
                    discProb = 0.10; maxDisc = 8.0; qtyMax = 4;
                }
                case 2 -> { // DISCOUNT_SENSITIVE: buys heavily on promos
                    orderCount = 6 + rnd.nextInt(3);
                    minDaysAgo = 5; maxDaysAgo = 155;
                    discProb = 0.88; maxDisc = 28.0; qtyMax = 2;
                }
                case 3 -> { // NEW: 1-2 recent purchases
                    orderCount = 1 + rnd.nextInt(2);
                    minDaysAgo = 3; maxDaysAgo = 24;
                    discProb = 0.35; maxDisc = 15.0; qtyMax = 2;
                }
                case 4 -> { // INACTIVE: last purchase 95-175 days ago
                    orderCount = 3 + rnd.nextInt(3);
                    minDaysAgo = 95; maxDaysAgo = 175;
                    discProb = 0.45; maxDisc = 20.0; qtyMax = 2;
                }
                default -> { // POTENTIAL_LOYAL: 4-5 steady orders in last 2 months
                    orderCount = 4 + rnd.nextInt(2);
                    minDaysAgo = 8; maxDaysAgo = 80;
                    discProb = 0.30; maxDisc = 15.0; qtyMax = 2;
                }
            }

            // Give each customer 1-2 preferred product indices for natural category affinity
            int prefIdx1 = (idx * 2) % products.size();
            int prefIdx2 = (prefIdx1 + 1) % products.size();

            for (int o = 0; o < orderCount; o++) {
                orderSeq++;
                String orderNum = "ORD-" + orderSeq;
                int daysAgo = o == 0 ? minDaysAgo : minDaysAgo + rnd.nextInt(Math.max(2, maxDaysAgo - minDaysAgo));
                LocalDateTime txDate = now.minusDays(daysAgo).minusHours(rnd.nextInt(12));

                Product primaryProd = (o % 3 != 2) ? products.get(prefIdx1) : products.get(prefIdx2);
                double disc = rnd.nextDouble() < discProb ? (10.0 + rnd.nextInt((int) Math.max(5, maxDisc - 9))) : 0.0;
                int qty = 1 + rnd.nextInt(qtyMax);

                txns.add(buildTx(orderNum, customer, primaryProd, homeStore, qty, disc, txDate));

                // 35% multi-item basket for real product affinity co-occurrence
                if (rnd.nextDouble() < 0.35) {
                    Product companion = products.get((prefIdx1 + 6) % products.size());
                    txns.add(buildTx(orderNum, customer, companion, homeStore, 1, disc, txDate));
                }
            }
        }
        transactionRepository.saveAll(txns);
    }

    private Transaction buildTx(String orderNum, Customer c, Product p, Store s, int qty, double disc, LocalDateTime date) {
        Transaction t = new Transaction();
        t.setOrderNumber(orderNum);
        t.setCustomer(c);
        t.setProduct(p);
        t.setStore(s);
        t.setQuantity(qty);
        t.setUnitPrice(p.getSellingPrice());
        t.setDiscountPercent(disc);
        double total = Math.round(qty * p.getSellingPrice() * (1.0 - disc / 100.0) * 100.0) / 100.0;
        t.setTotalAmount(total);
        t.setTransactionDate(date);
        return t;
    }

    private void seedInventory(List<Product> products, List<Store> stores) {
        List<Inventory> savedList = new ArrayList<>();
        List<InventoryTransaction> audits = new ArrayList<>();

        for (int pIdx = 0; pIdx < products.size(); pIdx++) {
            Product product = products.get(pIdx);
            for (int sIdx = 0; sIdx < stores.size(); sIdx++) {
                Store store = stores.get(sIdx);
                int pattern = (pIdx + sIdx) % 6;
                int stock;
                int reorder = 25;
                int maxOpt = 110;

                // Mix of OVERSTOCKED, LOW_STOCK, OUT_OF_STOCK, and HEALTHY
                if (pattern == 0) {
                    stock = 195 + (pIdx * 7); // OVERSTOCKED (Scenario B)
                } else if (pattern == 1) {
                    stock = 12 + (sIdx * 2); // LOW_STOCK (Scenario A)
                } else if (pattern == 2 && sIdx == 2) {
                    stock = 0; // OUT_OF_STOCK (Critical Alert)
                } else if (pattern == 3) {
                    stock = 165; // OVERSTOCKED
                } else {
                    stock = 55 + ((pIdx * 5 + sIdx * 8) % 35); // HEALTHY
                }

                Inventory inv = new Inventory();
                inv.setProduct(product);
                inv.setStore(store);
                inv.setCurrentStock(stock);
                inv.setReorderLevel(reorder);
                inv.setMaxOptimalStock(maxOpt);
                inv.setEstimatedDemand(Math.max(15, product.getBaseMonthlyDemand() / 3));
                inv.setLastUpdated(LocalDateTime.now());
                savedList.add(inv);
            }
        }

        List<Inventory> persisted = inventoryRepository.saveAll(savedList);
        for (Inventory inv : persisted) {
            InventoryTransaction tx = new InventoryTransaction();
            tx.setInventory(inv);
            tx.setChangeType(InventoryChangeType.INITIAL);
            tx.setQuantityChange(inv.getCurrentStock());
            tx.setPreviousStock(0);
            tx.setNewStock(inv.getCurrentStock());
            tx.setReason("Initial synthetic omnichannel inventory load");
            tx.setCreatedAt(LocalDateTime.now().minusDays(7));
            audits.add(tx);
        }
        inventoryTransactionRepository.saveAll(audits);
    }

    private void seedPromotions(List<Product> products) {
        LocalDate today = LocalDate.now();
        List<Promotion> promos = List.of(
            makePromo("Autumn Audio Overstock Clearance", products.get(0), CustomerSegment.DISCOUNT_SENSITIVE, "North", 22.0,
                today.minusDays(5), today.plusDays(14), 85, 85, 11867.70, 5237.70, 44.13, RiskLevel.LOW, CampaignStatus.ACTIVE,
                "Targeted overstock clearance for Discount-Sensitive buyers in North hub."),
            makePromo("Loyal Wellness Mat Bundle", products.get(8), CustomerSegment.LOYAL, "West", 12.0,
                today.plusDays(2), today.plusDays(16), 54, 54, 3231.36, 2043.36, 63.24, RiskLevel.LOW, CampaignStatus.APPROVED,
                "Loyalty retention incentive matched to West Coast Fitness & Wellness affinity."),
            makePromo("Vitamin C Serum Flash Discovery", products.get(10), CustomerSegment.NEW, "East", 15.0,
                today.plusDays(1), today.plusDays(15), 62, 62, 2845.80, 1977.80, 69.50, RiskLevel.LOW, CampaignStatus.PENDING_APPROVAL,
                "High-margin beauty acquisition offer pending marketing approval."),
            makePromo("Merino Commuter VIP Preview", products.get(3), CustomerSegment.HIGH_VALUE, "North", 10.0,
                today.minusDays(25), today.minusDays(5), 48, 46, 6003.00, 3795.00, 63.22, RiskLevel.LOW, CampaignStatus.COMPLETED,
                "Completed high-value VIP early-access campaign."),
            makePromo("GaN Charger Deep Discount Test", products.get(2), CustomerSegment.DISCOUNT_SENSITIVE, "South", 25.0,
                today.plusDays(3), today.plusDays(12), 90, 75, 1912.50, -187.50, -9.80, RiskLevel.HIGH, CampaignStatus.REJECTED,
                "Rejected by Profitability Engine: 25% discount produces negative unit margin on low-margin SKU."),
            makePromo("Espresso Set Weekend Draft", products.get(7), CustomerSegment.POTENTIAL_LOYAL, "South", 15.0,
                today.plusDays(7), today.plusDays(17), 38, 38, 2519.40, 1607.40, 63.80, RiskLevel.LOW, CampaignStatus.DRAFT,
                "Draft regional homeware campaign ready for simulation check.")
        );
        promos.get(4).setRejectionReason("Violates 12% minimum profit margin constraint (-9.8% margin at 25% discount).");

        List<Promotion> saved = promotionRepository.saveAll(promos);

        // Record actual performance for ACTIVE and COMPLETED campaigns
        CampaignPerformance activePerf = new CampaignPerformance();
        activePerf.setPromotion(saved.get(0));
        activePerf.setActualUnitsSold(38);
        activePerf.setActualRevenue(5305.56);
        activePerf.setActualProfit(2341.56);
        activePerf.setConversionRate(6.4);
        activePerf.setRoiPercent(44.13);
        activePerf.setRecordedDate(today);

        CampaignPerformance completedPerf = new CampaignPerformance();
        completedPerf.setPromotion(saved.get(3));
        completedPerf.setActualUnitsSold(44);
        completedPerf.setActualRevenue(5742.00);
        completedPerf.setActualProfit(3630.00);
        completedPerf.setConversionRate(8.1);
        completedPerf.setRoiPercent(63.22);
        completedPerf.setRecordedDate(today.minusDays(5));

        performanceRepository.saveAll(List.of(activePerf, completedPerf));
    }

    private Promotion makePromo(
        String name, Product p, CustomerSegment seg, String region, double disc,
        LocalDate start, LocalDate end, int predDemand, int achUnits,
        double rev, double profit, double margin, RiskLevel risk, CampaignStatus status, String explanation
    ) {
        Promotion pr = new Promotion();
        pr.setCampaignName(name);
        pr.setProduct(p);
        pr.setTargetSegment(seg);
        pr.setRegion(region);
        pr.setDiscountPercentage(disc);
        pr.setStartDate(start);
        pr.setEndDate(end);
        pr.setPredictedDemand(predDemand);
        pr.setAchievableUnits(achUnits);
        pr.setPredictedRevenue(rev);
        pr.setPredictedProfit(profit);
        pr.setProfitMarginPercent(margin);
        pr.setRiskLevel(risk);
        pr.setStatus(status);
        pr.setExplanation(explanation);
        return pr;
    }
}
