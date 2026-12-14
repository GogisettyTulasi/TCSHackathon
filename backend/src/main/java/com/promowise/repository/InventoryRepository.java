package com.promowise.repository;

import com.promowise.entity.Inventory;
import com.promowise.entity.StockStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    Optional<Inventory> findByProductIdAndStoreId(Long productId, Long storeId);
    List<Inventory> findByProductId(Long productId);
    List<Inventory> findByStoreRegionIgnoreCase(String region);
    List<Inventory> findByStockStatusIn(List<StockStatus> statuses);
}
