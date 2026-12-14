package com.promowise.inventory;

import com.promowise.analytics.DemandEstimationService;
import com.promowise.dto.InventoryDtos.*;
import com.promowise.entity.*;
import com.promowise.repository.InventoryRepository;
import com.promowise.repository.InventoryTransactionRepository;
import com.promowise.repository.ProductRepository;
import com.promowise.repository.StoreRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;
    private final DemandEstimationService demandEstimationService;

    @Value("${promowise.overstock-multiplier:2.2}")
    private double overstockMultiplier;

    public InventoryService(
        InventoryRepository inventoryRepository,
        InventoryTransactionRepository inventoryTransactionRepository,
        ProductRepository productRepository,
        StoreRepository storeRepository,
        DemandEstimationService demandEstimationService
    ) {
        this.inventoryRepository = inventoryRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.productRepository = productRepository;
        this.storeRepository = storeRepository;
        this.demandEstimationService = demandEstimationService;
    }

    public List<InventoryDto> getInventory(String region, String status, String category, String search) {
        return inventoryRepository.findAll().stream()
            .filter(inv -> region == null || region.isBlank() || region.equalsIgnoreCase("ALL")
                || inv.getStore().getRegion().equalsIgnoreCase(region))
            .filter(inv -> status == null || status.isBlank() || status.equalsIgnoreCase("ALL")
                || inv.getStockStatus().name().equalsIgnoreCase(status))
            .filter(inv -> category == null || category.isBlank() || category.equalsIgnoreCase("ALL")
                || inv.getProduct().getCategory().equalsIgnoreCase(category))
            .filter(inv -> search == null || search.isBlank()
                || inv.getProduct().getName().toLowerCase().contains(search.toLowerCase())
                || inv.getProduct().getSku().toLowerCase().contains(search.toLowerCase())
                || inv.getStore().getName().toLowerCase().contains(search.toLowerCase()))
            .sorted(Comparator.comparing(Inventory::getId))
            .map(this::toDto)
            .toList();
    }

    @Transactional
    public InventoryDto createOrAddInventory(InventoryRequestDto req) {
        if (req.getCurrentStock() < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
        Product product = productRepository.findById(req.getProductId())
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + req.getProductId()));
        Store store = storeRepository.findById(req.getStoreId())
            .orElseThrow(() -> new IllegalArgumentException("Store not found: " + req.getStoreId()));

        Inventory inv = inventoryRepository.findByProductIdAndStoreId(product.getId(), store.getId())
            .orElse(null);

        if (inv != null) {
            int prev = inv.getCurrentStock();
            int next = prev + req.getCurrentStock();
            inv.setCurrentStock(next);
            inv.setReorderLevel(req.getReorderLevel());
            inv.setMaxOptimalStock(req.getMaxOptimalStock());
            refreshInventoryMetrics(inv);
            Inventory saved = inventoryRepository.save(inv);
            recordTransaction(saved, InventoryChangeType.RESTOCK, req.getCurrentStock(), prev, next,
                req.getReason() != null ? req.getReason() : "Added inventory stock");
            return toDto(saved);
        }

        Inventory created = new Inventory();
        created.setProduct(product);
        created.setStore(store);
        created.setCurrentStock(req.getCurrentStock());
        created.setReorderLevel(req.getReorderLevel());
        created.setMaxOptimalStock(req.getMaxOptimalStock());
        refreshInventoryMetrics(created);
        Inventory saved = inventoryRepository.save(created);
        recordTransaction(saved, InventoryChangeType.INITIAL, req.getCurrentStock(), 0, req.getCurrentStock(),
            req.getReason() != null ? req.getReason() : "Initial store inventory created");
        return toDto(saved);
    }

    @Transactional
    public InventoryDto updateInventory(Long id, InventoryUpdateDto req) {
        Inventory inv = inventoryRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Inventory record not found: " + id));

        int prev = inv.getCurrentStock();
        int next = prev;
        if (req.getCurrentStock() != null) {
            next = req.getCurrentStock();
        } else if (req.getStockDelta() != null) {
            next = prev + req.getStockDelta();
        }

        if (next < 0) {
            throw new IllegalArgumentException(
                "Stock cannot be negative. Current stock is " + prev + " units."
            );
        }

        if (req.getReorderLevel() != null) {
            inv.setReorderLevel(req.getReorderLevel());
        }
        if (req.getMaxOptimalStock() != null) {
            inv.setMaxOptimalStock(req.getMaxOptimalStock());
        }

        int delta = next - prev;
        inv.setCurrentStock(next);
        refreshInventoryMetrics(inv);
        Inventory saved = inventoryRepository.save(inv);

        if (delta != 0 || req.getReason() != null) {
            InventoryChangeType type = resolveChangeType(req.getChangeType(), delta);
            String reason = (req.getReason() != null && !req.getReason().isBlank())
                ? req.getReason()
                : (delta >= 0 ? "Manual stock replenishment" : "Manual stock adjustment");
            recordTransaction(saved, type, delta, prev, next, reason);
        }
        return toDto(saved);
    }

    @Transactional
    public void recalculateAllInventoryStatuses() {
        List<Inventory> all = inventoryRepository.findAll();
        for (Inventory inv : all) {
            refreshInventoryMetrics(inv);
        }
        inventoryRepository.saveAll(all);
    }

    public List<InventoryAlertDto> getInventoryAlerts() {
        return inventoryRepository.findAll().stream()
            .filter(inv -> inv.getStockStatus() != StockStatus.HEALTHY)
            .sorted(Comparator.comparingInt(inv -> statusPriority(inv.getStockStatus())))
            .map(this::toAlertDto)
            .toList();
    }

    public List<InventoryTransactionDto> getInventoryHistory() {
        return inventoryTransactionRepository.findTop100ByOrderByCreatedAtDesc().stream()
            .map(tx -> new InventoryTransactionDto(
                tx.getId(),
                tx.getInventory().getId(),
                tx.getInventory().getProduct().getName(),
                tx.getInventory().getStore().getName(),
                tx.getInventory().getStore().getRegion(),
                tx.getChangeType().name(),
                tx.getQuantityChange(),
                tx.getPreviousStock(),
                tx.getNewStock(),
                tx.getReason(),
                tx.getCreatedAt()
            ))
            .toList();
    }

    public void refreshInventoryMetrics(Inventory inv) {
        int demand = demandEstimationService.estimateBaselineDemand(
            inv.getProduct(),
            inv.getStore().getRegion()
        );
        inv.setEstimatedDemand(demand);
        inv.setStockStatus(computeStatus(inv.getCurrentStock(), inv.getReorderLevel(), inv.getMaxOptimalStock(), demand));
        inv.setLastUpdated(LocalDateTime.now());
    }

    public StockStatus computeStatus(int currentStock, int reorderLevel, int maxOptimalStock, int estimatedDemand) {
        if (currentStock <= 0) {
            return StockStatus.OUT_OF_STOCK;
        }
        if (currentStock <= reorderLevel || currentStock < estimatedDemand * 0.75) {
            return StockStatus.LOW_STOCK;
        }
        int overstockThreshold = Math.max(maxOptimalStock, (int) Math.round(estimatedDemand * overstockMultiplier));
        if (currentStock >= overstockThreshold) {
            return StockStatus.OVERSTOCKED;
        }
        return StockStatus.HEALTHY;
    }

    public InventoryDto toDto(Inventory inv) {
        int suggestedReorder = computeSuggestedReorderQty(inv);
        String suggestion = buildReorderSuggestion(inv, suggestedReorder);
        double dailyDemand = Math.max(0.25, inv.getEstimatedDemand() / 30.0);
        double daysOfCover = Math.round((inv.getCurrentStock() / dailyDemand) * 10.0) / 10.0;

        return new InventoryDto(
            inv.getId(),
            inv.getProduct().getId(),
            inv.getProduct().getName(),
            inv.getProduct().getSku(),
            inv.getProduct().getCategory(),
            inv.getStore().getId(),
            inv.getStore().getName(),
            inv.getStore().getRegion(),
            inv.getCurrentStock(),
            inv.getReorderLevel(),
            inv.getMaxOptimalStock(),
            inv.getProduct().getUnitCost(),
            inv.getProduct().getSellingPrice(),
            inv.getProduct().getProfitMarginPercent(),
            inv.getEstimatedDemand(),
            inv.getStockStatus().name(),
            suggestion,
            suggestedReorder,
            daysOfCover,
            inv.getLastUpdated()
        );
    }

    private InventoryAlertDto toAlertDto(Inventory inv) {
        int reorderQty = computeSuggestedReorderQty(inv);
        String severity = switch (inv.getStockStatus()) {
            case OUT_OF_STOCK -> "CRITICAL";
            case LOW_STOCK -> "WARNING";
            case OVERSTOCKED -> "INFO";
            case HEALTHY -> "OK";
        };
        String message = switch (inv.getStockStatus()) {
            case OUT_OF_STOCK -> "Out of stock at " + inv.getStore().getName() + " while monthly demand is " + inv.getEstimatedDemand() + " units.";
            case LOW_STOCK -> "Stock (" + inv.getCurrentStock() + ") is below safe threshold for demand (" + inv.getEstimatedDemand() + " units/mo).";
            case OVERSTOCKED -> "Excess inventory (" + inv.getCurrentStock() + " units vs " + inv.getEstimatedDemand() + " monthly demand).";
            case HEALTHY -> "Stock levels are balanced.";
        };
        String action = switch (inv.getStockStatus()) {
            case OUT_OF_STOCK, LOW_STOCK -> "Replenish " + reorderQty + " units & pause aggressive promotions.";
            case OVERSTOCKED -> "Launch targeted promotion to clear excess units profitably.";
            case HEALTHY -> "Maintain standard replenishment cadence.";
        };

        return new InventoryAlertDto(
            inv.getId(),
            inv.getProduct().getId(),
            inv.getProduct().getName(),
            inv.getProduct().getSku(),
            inv.getProduct().getCategory(),
            inv.getStore().getName(),
            inv.getStore().getRegion(),
            inv.getCurrentStock(),
            inv.getReorderLevel(),
            inv.getEstimatedDemand(),
            inv.getStockStatus().name(),
            severity,
            message,
            action,
            reorderQty
        );
    }

    private int computeSuggestedReorderQty(Inventory inv) {
        if (inv.getStockStatus() == StockStatus.OUT_OF_STOCK || inv.getStockStatus() == StockStatus.LOW_STOCK) {
            int target = Math.max(inv.getReorderLevel() * 2, (int) Math.round(inv.getEstimatedDemand() * 1.5));
            return Math.max(10, target - inv.getCurrentStock());
        }
        return 0;
    }

    private String buildReorderSuggestion(Inventory inv, int reorderQty) {
        return switch (inv.getStockStatus()) {
            case OUT_OF_STOCK -> "Immediate restock required: order " + reorderQty + " units";
            case LOW_STOCK -> "Reorder suggested: +" + reorderQty + " units";
            case OVERSTOCKED -> "Excess stock: run targeted clearance promo";
            case HEALTHY -> "Optimal stock alignment";
        };
    }

    private void recordTransaction(
        Inventory inv,
        InventoryChangeType type,
        int delta,
        int prev,
        int next,
        String reason
    ) {
        InventoryTransaction tx = new InventoryTransaction();
        tx.setInventory(inv);
        tx.setChangeType(type);
        tx.setQuantityChange(delta);
        tx.setPreviousStock(prev);
        tx.setNewStock(next);
        tx.setReason(reason);
        tx.setCreatedAt(LocalDateTime.now());
        inventoryTransactionRepository.save(tx);
    }

    private InventoryChangeType resolveChangeType(String raw, int delta) {
        if (raw != null && !raw.isBlank()) {
            try {
                return InventoryChangeType.valueOf(raw.toUpperCase());
            } catch (IllegalArgumentException ignored) {}
        }
        return delta >= 0 ? InventoryChangeType.RESTOCK : InventoryChangeType.ADJUSTMENT;
    }

    private int statusPriority(StockStatus status) {
        return switch (status) {
            case OUT_OF_STOCK -> 0;
            case LOW_STOCK -> 1;
            case OVERSTOCKED -> 2;
            case HEALTHY -> 3;
        };
    }
}
