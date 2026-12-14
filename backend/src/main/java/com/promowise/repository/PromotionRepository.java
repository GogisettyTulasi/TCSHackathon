package com.promowise.repository;

import com.promowise.entity.CampaignStatus;
import com.promowise.entity.Promotion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {
    List<Promotion> findAllByOrderByCreatedAtDesc();
    List<Promotion> findByStatusIn(List<CampaignStatus> statuses);
}
