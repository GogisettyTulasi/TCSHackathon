package com.promowise.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public final class InventoryDtos {

    private InventoryDtos() {}

    public record InventoryDto(
        Long id,
        Long productId,
        String productName,
        String sku,
        String category,
        Long storeId,
        String storeName,
        String region,
        int currentStock,
        int reorderLevel,
        int maxOptimalStock,
        double unitCost,
        double sellingPrice,
        double profitMarginPercent,
        int estimatedDemand,
        String stockStatus,
        String reorderSuggestion,
        int suggestedReorderQty,
        double daysOfCover,
        LocalDateTime lastUpdated
    ) {}

    public static class InventoryRequestDto {
        @NotNull(message = "Product ID is required")
        private Long productId;

        @NotNull(message = "Store ID is required")
        private Long storeId;

        @Min(value = 0, message = "Current stock cannot be negative")
        private int currentStock;

        @Min(value = 0, message = "Reorder level cannot be negative")
        private int reorderLevel = 25;

        @Min(value = 1, message = "Max optimal stock must be positive")
        private int maxOptimalStock = 120;

        private String reason;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }

        public Long getStoreId() { return storeId; }
        public void setStoreId(Long storeId) { this.storeId = storeId; }

        public int getCurrentStock() { return currentStock; }
        public void setCurrentStock(int currentStock) { this.currentStock = currentStock; }

        public int getReorderLevel() { return reorderLevel; }
        public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }

        public int getMaxOptimalStock() { return maxOptimalStock; }
        public void setMaxOptimalStock(int maxOptimalStock) { this.maxOptimalStock = maxOptimalStock; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class InventoryUpdateDto {
        @Min(value = 0, message = "Stock cannot be negative")
        private Integer currentStock;

        private Integer stockDelta;

        @Min(value = 0, message = "Reorder level cannot be negative")
        private Integer reorderLevel;

        @Min(value = 1, message = "Max optimal stock must be positive")
        private Integer maxOptimalStock;

        private String changeType;
        private String reason;

        public Integer getCurrentStock() { return currentStock; }
        public void setCurrentStock(Integer currentStock) { this.currentStock = currentStock; }

        public Integer getStockDelta() { return stockDelta; }
        public void setStockDelta(Integer stockDelta) { this.stockDelta = stockDelta; }

        public Integer getReorderLevel() { return reorderLevel; }
        public void setReorderLevel(Integer reorderLevel) { this.reorderLevel = reorderLevel; }

        public Integer getMaxOptimalStock() { return maxOptimalStock; }
        public void setMaxOptimalStock(Integer maxOptimalStock) { this.maxOptimalStock = maxOptimalStock; }

        public String getChangeType() { return changeType; }
        public void setChangeType(String changeType) { this.changeType = changeType; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public record InventoryAlertDto(
        Long inventoryId,
        Long productId,
        String productName,
        String sku,
        String category,
        String storeName,
        String region,
        int currentStock,
        int reorderLevel,
        int estimatedDemand,
        String stockStatus,
        String severity,
        String message,
        String recommendedAction,
        int suggestedReorderQty
    ) {}

    public record InventoryTransactionDto(
        Long id,
        Long inventoryId,
        String productName,
        String storeName,
        String region,
        String changeType,
        int quantityChange,
        int previousStock,
        int newStock,
        String reason,
        LocalDateTime timestamp
    ) {}
}
