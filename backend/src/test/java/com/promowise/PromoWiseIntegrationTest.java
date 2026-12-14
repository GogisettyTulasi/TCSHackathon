package com.promowise;

import com.promowise.dto.InventoryDtos.InventoryUpdateDto;
import com.promowise.dto.PromotionDtos.*;
import com.promowise.inventory.InventoryService;
import com.promowise.promotion.PromotionService;
import com.promowise.promotion.SimulationService;
import com.promowise.recommendation.ProfitabilityCalculator;
import com.promowise.recommendation.PromotionRecommendationEngine;
import com.promowise.repository.CustomerRepository;
import com.promowise.repository.InventoryRepository;
import com.promowise.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class PromoWiseIntegrationTest {

    @Autowired private CustomerRepository customerRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private InventoryRepository inventoryRepository;
    @Autowired private InventoryService inventoryService;
    @Autowired private PromotionRecommendationEngine recommendationEngine;
    @Autowired private SimulationService simulationService;
    @Autowired private PromotionService promotionService;
    @Autowired private ProfitabilityCalculator calculator;

    @Test
    void seedDataAndSegmentationLoaded() {
        assertTrue(customerRepository.count() >= 30);
        assertTrue(productRepository.count() >= 10);
        assertTrue(inventoryRepository.count() >= 40);
    }

    @Test
    void profitCalculationsRespectAvailableStockCap() {
        var metrics = calculator.calculate(100.0, 50.0, 20.0, 150, 80);
        assertEquals(80.0, metrics.discountedPrice());
        assertEquals(30.0, metrics.unitProfit());
        assertEquals(80, metrics.achievableUnitsSold());
        assertEquals(6400.0, metrics.expectedRevenue());
        assertEquals(2400.0, metrics.grossProfit());
        assertEquals(37.5, metrics.profitMarginPercent());
    }

    @Test
    void inventoryRejectsNegativeStockAndUpdatesRecommendations() {
        var firstInv = inventoryRepository.findAll().get(0);

        InventoryUpdateDto badUpdate = new InventoryUpdateDto();
        badUpdate.setCurrentStock(-5);
        assertThrows(IllegalArgumentException.class,
            () -> inventoryService.updateInventory(firstInv.getId(), badUpdate));

        InventoryUpdateDto lowUpdate = new InventoryUpdateDto();
        lowUpdate.setCurrentStock(3);
        lowUpdate.setReason("Integration test depletion");
        var updated = inventoryService.updateInventory(firstInv.getId(), lowUpdate);
        assertEquals("LOW_STOCK", updated.stockStatus());

        List<PromotionRecommendationDto> recs = recommendationEngine.generateRecommendations(null, null, null);
        assertFalse(recs.isEmpty());
        assertTrue(recs.stream().anyMatch(r ->
            r.productId().equals(firstInv.getProduct().getId())
                && r.storeId().equals(firstInv.getStore().getId())
                && r.scenarioType().equals("SCENARIO_A_SHORTAGE_AVOIDANCE")));
    }

    @Test
    void simulatorAndCampaignApprovalLifecycleWork() {
        var product = productRepository.findAll().get(0);
        SimulationRequestDto simReq = new SimulationRequestDto();
        simReq.setProductId(product.getId());
        simReq.setTargetSegment("DISCOUNT_SENSITIVE");
        simReq.setRegion("North");
        simReq.setDiscountPercentage(20.0);
        simReq.setCampaignDurationDays(14);

        SimulationResponseDto simRes = simulationService.simulate(simReq);
        assertEquals(3, simRes.comparisons().size());
        assertTrue(simRes.achievableUnitsSold() <= simRes.availableStock());

        PromotionRequestDto promoReq = new PromotionRequestDto();
        promoReq.setCampaignName("Integration Test Promo");
        promoReq.setProductId(product.getId());
        promoReq.setTargetSegment("LOYAL");
        promoReq.setRegion("North");
        promoReq.setDiscountPercentage(15.0);
        promoReq.setStartDate(LocalDate.now());
        promoReq.setEndDate(LocalDate.now().plusDays(10));

        var created = promotionService.createPromotion(promoReq);
        assertEquals("PENDING_APPROVAL", created.status());

        var approved = promotionService.approvePromotion(created.id());
        assertEquals("ACTIVE", approved.status());
    }
}
