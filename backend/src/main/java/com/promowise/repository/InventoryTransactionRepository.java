package com.promowise.repository;

import com.promowise.entity.InventoryTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
    List<InventoryTransaction> findTop100ByOrderByCreatedAtDesc();
    List<InventoryTransaction> findByInventoryIdOrderByCreatedAtDesc(Long inventoryId);
}
