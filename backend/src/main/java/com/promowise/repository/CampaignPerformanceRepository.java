package com.promowise.repository;

import com.promowise.entity.CampaignPerformance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CampaignPerformanceRepository extends JpaRepository<CampaignPerformance, Long> {
    Optional<CampaignPerformance> findByPromotionId(Long promotionId);
}
