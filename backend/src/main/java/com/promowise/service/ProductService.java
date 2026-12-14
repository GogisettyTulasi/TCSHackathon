package com.promowise.service;

import com.promowise.dto.ProductDtos.ProductDto;
import com.promowise.dto.ProductDtos.ProductRequestDto;
import com.promowise.entity.Inventory;
import com.promowise.entity.InventoryChangeType;
import com.promowise.entity.InventoryTransaction;
import com.promowise.entity.Product;
import com.promowise.entity.Store;
import com.promowise.inventory.InventoryService;
import com.promowise.repository.InventoryRepository;
import com.promowise.repository.InventoryTransactionRepository;
import com.promowise.repository.ProductRepository;
import com.promowise.repository.StoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Comparator;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final InventoryService inventoryService;

    public ProductService(
        ProductRepository productRepository,
        StoreRepository storeRepository,
        InventoryRepository inventoryRepository,
        InventoryTransactionRepository inventoryTransactionRepository,
        InventoryService inventoryService
    ) {
        this.productRepository = productRepository;
        this.storeRepository = storeRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.inventoryService = inventoryService;
    }

    public List<ProductDto> getProducts(String category, String search) {
        return productRepository.findAll().stream()
            .filter(p -> category == null || category.isBlank() || category.equalsIgnoreCase("ALL")
                || p.getCategory().equalsIgnoreCase(category))
            .filter(p -> search == null || search.isBlank()
                || p.getName().toLowerCase().contains(search.toLowerCase())
                || p.getSku().toLowerCase().contains(search.toLowerCase())
                || p.getBrand().toLowerCase().contains(search.toLowerCase()))
            .sorted(Comparator.comparing(Product::getId))
            .map(this::toDto)
            .toList();
    }

    @Transactional
    public ProductDto createProduct(ProductRequestDto req) {
        productRepository.findBySkuIgnoreCase(req.getSku()).ifPresent(existing -> {
            throw new IllegalArgumentException("Product SKU already exists: " + req.getSku());
        });

        Product p = new Product();
        applyFields(p, req);
        Product saved = productRepository.save(p);

        // Initialize inventory across existing stores so new products immediately enter planning
        List<Store> stores = storeRepository.findAll();
        for (Store store : stores) {
            Inventory inv = new Inventory();
            inv.setProduct(saved);
            inv.setStore(store);
            inv.setCurrentStock(40);
            inv.setReorderLevel(20);
            inv.setMaxOptimalStock(110);
            inventoryService.refreshInventoryMetrics(inv);
            Inventory savedInv = inventoryRepository.save(inv);

            InventoryTransaction tx = new InventoryTransaction();
            tx.setInventory(savedInv);
            tx.setChangeType(InventoryChangeType.INITIAL);
            tx.setQuantityChange(40);
            tx.setPreviousStock(0);
            tx.setNewStock(40);
            tx.setReason("Auto-initialized stock for new product " + saved.getSku());
            inventoryTransactionRepository.save(tx);
        }

        return toDto(saved);
    }

    @Transactional
    public ProductDto updateProduct(Long id, ProductRequestDto req) {
        Product p = productRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + id));
        applyFields(p, req);
        Product saved = productRepository.save(p);

        // Refresh inventory metrics tied to this product
        List<Inventory> related = inventoryRepository.findByProductId(saved.getId());
        for (Inventory inv : related) {
            inventoryService.refreshInventoryMetrics(inv);
        }
        inventoryRepository.saveAll(related);

        return toDto(saved);
    }

    private void applyFields(Product p, ProductRequestDto req) {
        p.setSku(req.getSku().trim().toUpperCase());
        p.setName(req.getName().trim());
        p.setCategory(req.getCategory().trim());
        p.setBrand(req.getBrand().trim());
        p.setUnitCost(req.getUnitCost());
        p.setSellingPrice(req.getSellingPrice());
        p.setBaseMonthlyDemand(req.getBaseMonthlyDemand());
        p.setDescription(req.getDescription());
        p.setActive(req.isActive());
    }

    public ProductDto toDto(Product p) {
        return new ProductDto(
            p.getId(),
            p.getSku(),
            p.getName(),
            p.getCategory(),
            p.getBrand(),
            p.getUnitCost(),
            p.getSellingPrice(),
            p.getProfitMarginPercent(),
            p.getBaseMonthlyDemand(),
            p.getDescription(),
            p.isActive()
        );
    }
}
