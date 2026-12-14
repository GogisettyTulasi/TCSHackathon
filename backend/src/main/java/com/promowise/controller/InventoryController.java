package com.promowise.controller;

import com.promowise.dto.InventoryDtos.*;
import com.promowise.entity.Store;
import com.promowise.inventory.InventoryService;
import com.promowise.repository.StoreRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Inventory Management", description = "Omnichannel stock tracking, alerts, reorder suggestions, and audit history")
public class InventoryController {

    private final InventoryService inventoryService;
    private final StoreRepository storeRepository;

    public InventoryController(InventoryService inventoryService, StoreRepository storeRepository) {
        this.inventoryService = inventoryService;
        this.storeRepository = storeRepository;
    }

    @GetMapping
    @Operation(summary = "List inventory across stores and regions")
    public List<InventoryDto> getInventory(
        @RequestParam(required = false) String region,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String search
    ) {
        return inventoryService.getInventory(region, status, category, search);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create or restock store inventory")
    public InventoryDto createInventory(@Valid @RequestBody InventoryRequestDto request) {
        return inventoryService.createOrAddInventory(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update inventory stock or reorder thresholds (never negative)")
    public InventoryDto updateInventory(@PathVariable Long id, @Valid @RequestBody InventoryUpdateDto request) {
        return inventoryService.updateInventory(id, request);
    }

    @GetMapping("/alerts")
    @Operation(summary = "Get active low-stock, out-of-stock, and overstock alerts")
    public List<InventoryAlertDto> getAlerts() {
        return inventoryService.getInventoryAlerts();
    }

    @GetMapping("/history")
    @Operation(summary = "Get recent inventory stock movement history")
    public List<InventoryTransactionDto> getHistory() {
        return inventoryService.getInventoryHistory();
    }

    @GetMapping("/stores")
    @Operation(summary = "List available store locations")
    public List<Store> getStores() {
        return storeRepository.findAll();
    }
}
