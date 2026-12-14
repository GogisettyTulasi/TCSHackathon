package com.promowise.promotion;

import com.promowise.analytics.DemandEstimationService;
import com.promowise.dto.PromotionDtos.*;
import com.promowise.entity.*;
import com.promowise.recommendation.ProfitabilityCalculator;
import com.promowise.recommendation.ProfitabilityCalculator.ProfitMetrics;
import com.promowise.repository.CampaignPerformanceRepository;
import com.promowise.repository.ProductRepository;
import com.promowise.repository.PromotionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class PromotionService {

    private final PromotionRepository promotionRepository;
    private final ProductRepository productRepository;
    private final CampaignPerformanceRepository performanceRepository;
    private final DemandEstimationService demandEstimationService;
    private final SimulationService simulationService;
    private final ProfitabilityCalculator calculator;

    public PromotionService(
        PromotionRepository promotionRepository,
        ProductRepository productRepository,
        CampaignPerformanceRepository performanceRepository,
        DemandEstimationService demandEstimationService,
        SimulationService simulationService,
        ProfitabilityCalculator calculator
    ) {
        this.promotionRepository = promotionRepository;
        this.productRepository = productRepository;
        this.performanceRepository = performanceRepository;
        this.demandEstimationService = demandEstimationService;
        this.simulationService = simulationService;
        this.calculator = calculator;
    }

    public List<PromotionDto> getAllPromotions() {
        return promotionRepository.findAllByOrderByCreatedAtDesc().stream()
            .map(this::toDto)
            .toList();
    }

    @Transactional
    public PromotionDto createPromotion(PromotionRequestDto req) {
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }
        Promotion promo = new Promotion();
        populateAndCalculate(promo, req);
        promo.setStatus(parseStatusOrDefault(req.getStatus(), CampaignStatus.PENDING_APPROVAL));
        promo.setCreatedAt(LocalDateTime.now());
        promo.setUpdatedAt(LocalDateTime.now());
        return toDto(promotionRepository.save(promo));
    }

    @Transactional
    public PromotionDto updatePromotion(Long id, PromotionRequestDto req) {
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }
        Promotion promo = promotionRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + id));
        populateAndCalculate(promo, req);
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            promo.setStatus(parseStatusOrDefault(req.getStatus(), promo.getStatus()));
        }
        promo.setUpdatedAt(LocalDateTime.now());
        return toDto(promotionRepository.save(promo));
    }

    @Transactional
    public PromotionDto approvePromotion(Long id) {
        Promotion promo = promotionRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + id));
        if (promo.getStatus() == CampaignStatus.REJECTED) {
            throw new IllegalArgumentException("Rejected campaign cannot be approved directly; edit and resubmit first.");
        }
        LocalDate today = LocalDate.now();
        promo.setStatus(!promo.getStartDate().isAfter(today) && !promo.getEndDate().isBefore(today)
            ? CampaignStatus.ACTIVE
            : CampaignStatus.APPROVED);
        promo.setRejectionReason(null);
        promo.setUpdatedAt(LocalDateTime.now());
        Promotion saved = promotionRepository.save(promo);

        // Seed or update initial performance tracking when active
        if (saved.getStatus() == CampaignStatus.ACTIVE && performanceRepository.findByPromotionId(saved.getId()).isEmpty()) {
            CampaignPerformance perf = new CampaignPerformance();
            perf.setPromotion(saved);
            int earlyUnits = Math.max(1, (int) Math.round(saved.getAchievableUnits() * 0.35));
            double discPrice = saved.getProduct().getSellingPrice() * (1.0 - saved.getDiscountPercentage() / 100.0);
            double rev = ProfitabilityCalculator.round2(earlyUnits * discPrice);
            double profit = ProfitabilityCalculator.round2(earlyUnits * (discPrice - saved.getProduct().getUnitCost()));
            perf.setActualUnitsSold(earlyUnits);
            perf.setActualRevenue(rev);
            perf.setActualProfit(profit);
            perf.setConversionRate(4.2);
            perf.setRoiPercent(rev > 0 ? ProfitabilityCalculator.round2((profit / rev) * 100.0) : 0.0);
            perf.setRecordedDate(today);
            performanceRepository.save(perf);
        }

        return toDto(saved);
    }

    @Transactional
    public PromotionDto rejectPromotion(Long id, String reason) {
        Promotion promo = promotionRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Campaign not found: " + id));
        promo.setStatus(CampaignStatus.REJECTED);
        promo.setRejectionReason((reason != null && !reason.isBlank()) ? reason : "Rejected during commercial review.");
        promo.setUpdatedAt(LocalDateTime.now());
        return toDto(promotionRepository.save(promo));
    }

    private void populateAndCalculate(Promotion promo, PromotionRequestDto req) {
        Product product = productRepository.findById(req.getProductId())
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + req.getProductId()));
        CustomerSegment segment = CustomerSegment.valueOf(req.getTargetSegment().trim().toUpperCase());
        int duration = (int) Math.max(1, ChronoUnit.DAYS.between(req.getStartDate(), req.getEndDate()) + 1);

        int availableStock = simulationService.resolveAvailableStock(product.getId(), req.getRegion());
        int predictedDemand = demandEstimationService.estimatePromotionalDemand(
            product, segment, req.getRegion(), req.getDiscountPercentage(), duration);

        ProfitMetrics metrics = calculator.calculate(
            product.getSellingPrice(), product.getUnitCost(),
            req.getDiscountPercentage(), predictedDemand, availableStock);

        RiskLevel risk = RiskLevel.LOW;
        if (metrics.unitProfit() <= 0 || metrics.profitMarginPercent() < 12.0) {
            risk = RiskLevel.HIGH;
        } else if (predictedDemand > availableStock) {
            risk = RiskLevel.MEDIUM;
        }

        promo.setCampaignName(req.getCampaignName().trim());
        promo.setProduct(product);
        promo.setTargetSegment(segment);
        promo.setRegion(req.getRegion().trim());
        promo.setDiscountPercentage(ProfitabilityCalculator.round2(req.getDiscountPercentage()));
        promo.setStartDate(req.getStartDate());
        promo.setEndDate(req.getEndDate());
        promo.setPredictedDemand(predictedDemand);
        promo.setAchievableUnits(metrics.achievableUnitsSold());
        promo.setPredictedRevenue(metrics.expectedRevenue());
        promo.setPredictedProfit(metrics.grossProfit());
        promo.setProfitMarginPercent(metrics.profitMarginPercent());
        promo.setRiskLevel(risk);

        if (req.getExplanation() != null && !req.getExplanation().isBlank()) {
            promo.setExplanation(req.getExplanation());
        } else {
            promo.setExplanation(String.format(
                "Targets %s in %s with %.0f%% discount across %d days. Stock: %d units, Predicted demand: %d, Achievable: %d, Est. Profit: $%.2f (%.1f%% margin).",
                segment.getDisplayName(), req.getRegion(), req.getDiscountPercentage(), duration,
                availableStock, predictedDemand, metrics.achievableUnitsSold(),
                metrics.grossProfit(), metrics.profitMarginPercent()
            ));
        }
    }

    private CampaignStatus parseStatusOrDefault(String raw, CampaignStatus fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return CampaignStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    public PromotionDto toDto(Promotion p) {
        CampaignPerformance perf = performanceRepository.findByPromotionId(p.getId()).orElse(null);
        return new PromotionDto(
            p.getId(),
            p.getCampaignName(),
            p.getProduct().getId(),
            p.getProduct().getName(),
            p.getProduct().getCategory(),
            p.getTargetSegment().name(),
            p.getTargetSegment().getDisplayName(),
            p.getRegion(),
            p.getDiscountPercentage(),
            p.getStartDate(),
            p.getEndDate(),
            p.getPredictedDemand(),
            p.getAchievableUnits(),
            p.getPredictedRevenue(),
            p.getPredictedProfit(),
            p.getProfitMarginPercent(),
            p.getRiskLevel().name(),
            p.getStatus().name(),
            p.getExplanation(),
            p.getRejectionReason(),
            perf != null ? perf.getActualUnitsSold() : null,
            perf != null ? perf.getActualRevenue() : null,
            perf != null ? perf.getActualProfit() : null,
            perf != null ? perf.getRoiPercent() : null,
            p.getCreatedAt()
        );
    }
}
