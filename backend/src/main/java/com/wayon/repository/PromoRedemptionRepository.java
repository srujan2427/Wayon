package com.wayon.repository;

import com.wayon.entity.PromoRedemption;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PromoRedemptionRepository extends JpaRepository<PromoRedemption, Long> {
    long countByPromoCodeIdAndUserId(Long promoCodeId, Long userId);
}
