package com.promowise.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "inventory",
    uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "store_id"})
)
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @Min(value = 0, message = "Stock cannot be negative")
    @Column(nullable = false)
    private int currentStock;

    @Min(value = 0, message = "Reorder level cannot be negative")
    @Column(nullable = false)
    private int reorderLevel;

    @Min(value = 1, message = "Optimal max stock must be positive")
    @Column(nullable = false)
    private int maxOptimalStock = 120;

    @Min(0)
    @Column(nullable = false)
    private int estimatedDemand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockStatus stockStatus = StockStatus.HEALTHY;

    private LocalDateTime lastUpdated = LocalDateTime.now();

    public Inventory() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }

    public Store getStore() { return store; }
    public void setStore(Store store) { this.store = store; }

    public int getCurrentStock() { return currentStock; }
    public void setCurrentStock(int currentStock) { this.currentStock = currentStock; }

    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }

    public int getMaxOptimalStock() { return maxOptimalStock; }
    public void setMaxOptimalStock(int maxOptimalStock) { this.maxOptimalStock = maxOptimalStock; }

    public int getEstimatedDemand() { return estimatedDemand; }
    public void setEstimatedDemand(int estimatedDemand) { this.estimatedDemand = estimatedDemand; }

    public StockStatus getStockStatus() { return stockStatus; }
    public void setStockStatus(StockStatus stockStatus) { this.stockStatus = stockStatus; }

    public LocalDateTime getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDateTime lastUpdated) { this.lastUpdated = lastUpdated; }
}
