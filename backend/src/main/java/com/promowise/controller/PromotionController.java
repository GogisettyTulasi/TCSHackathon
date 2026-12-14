package com.promowise.controller;

import com.promowise.dto.PromotionDtos.*;
import com.promowise.promotion.PromotionService;
import com.promowise.promotion.SimulationService;
import com.promowise.recommendation.PromotionRecommendationEngine;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/promotions")
@Tag(name = "AI Promotion Engine & Campaigns", description = "Personalized recommendations, What-If simulator, and campaign lifecycle")
public class PromotionController {

    private final PromotionRecommendationEngine recommendationEngine;
    private final SimulationService simulationService;
    private final PromotionService promotionService;

    public PromotionController(
        PromotionRecommendationEngine recommendationEngine,
        SimulationService simulationService,
        PromotionService promotionService
    ) {
        this.recommendationEngine = recommendationEngine;
        this.simulationService = simulationService;
        this.promotionService = promotionService;
    }

    @GetMapping("/recommendations")
    @Operation(summary = "Generate live AI promotion recommendations aligned with inventory & customer segments")
    public List<PromotionRecommendationDto> getRecommendations(
        @RequestParam(required = false) String region,
        @RequestParam(required = false) String segment,
        @RequestParam(required = false) String scenario
    ) {
        return recommendationEngine.generateRecommendations(region, segment, scenario);
    }

    @PostMapping("/simulate")
    @Operation(summary = "Run What-If profit & inventory impact simulation")
    public SimulationResponseDto simulate(@Valid @RequestBody SimulationRequestDto request) {
        return simulationService.simulate(request);
    }

    @GetMapping
    @Operation(summary = "List all promotion campaigns")
    public List<PromotionDto> getPromotions() {
        return promotionService.getAllPromotions();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a promotion campaign")
    public PromotionDto createPromotion(@Valid @RequestBody PromotionRequestDto request) {
        return promotionService.createPromotion(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing campaign")
    public PromotionDto updatePromotion(@PathVariable Long id, @Valid @RequestBody PromotionRequestDto request) {
        return promotionService.updatePromotion(id, request);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a campaign")
    public PromotionDto approvePromotion(@PathVariable Long id) {
        return promotionService.approvePromotion(id);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a campaign")
    public PromotionDto rejectPromotion(
        @PathVariable Long id,
        @RequestBody(required = false) RejectRequestDto request
    ) {
        return promotionService.rejectPromotion(id, request != null ? request.getReason() : null);
    }
}
