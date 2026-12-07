package com.wayon.service;

import com.wayon.dto.PaymentWalletDtos;
import com.wayon.entity.PromoCode;
import com.wayon.exception.ApiException;
import com.wayon.repository.PromoCodeRepository;
import com.wayon.repository.PromoRedemptionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
public class PromoService {

    private final PromoCodeRepository promoCodeRepository;
    private final PromoRedemptionRepository promoRedemptionRepository;

    public PromoService(
            PromoCodeRepository promoCodeRepository,
            PromoRedemptionRepository promoRedemptionRepository) {
        this.promoCodeRepository = promoCodeRepository;
        this.promoRedemptionRepository = promoRedemptionRepository;
    }

    @Transactional(readOnly = true)
    public List<PaymentWalletDtos.PromoCodeDto> listPublicActivePromos() {
        Instant now = Instant.now();
        return promoCodeRepository.findByActiveTrueOrderByMinBookingAmountAsc()
                .stream()
                .filter(p -> p.getExpiresAt().isAfter(now) && p.getTimesUsed() < p.getTotalUsageLimit())
                .map(PaymentWalletDtos.PromoCodeDto::from)
                .toList();
    }

    public record PromoEvaluation(boolean valid, PromoCode promo, BigDecimal discountAmount, String message) {}

    @Transactional(readOnly = true)
    public PromoEvaluation evaluate(String rawCode, BigDecimal subtotal, Long userId) {
        if (rawCode == null || rawCode.isBlank()) {
            return new PromoEvaluation(false, null, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP), null);
        }
        String code = rawCode.trim().toUpperCase();
        PromoCode promo = promoCodeRepository.findByCodeIgnoreCase(code).orElse(null);
        if (promo == null || !promo.isActive()) {
            return new PromoEvaluation(false, null, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    "Promo code '" + code + "' is not valid.");
        }
        if (promo.getExpiresAt().isBefore(Instant.now())) {
            return new PromoEvaluation(false, null, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    "Promo code '" + code + "' has expired.");
        }
        if (promo.getTimesUsed() >= promo.getTotalUsageLimit()) {
            return new PromoEvaluation(false, null, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    "Promo code '" + code + "' has reached its total usage limit.");
        }
        if (userId != null) {
            long userUsed = promoRedemptionRepository.countByPromoCodeIdAndUserId(promo.getId(), userId);
            if (userUsed >= promo.getUsageLimitPerUser()) {
                return new PromoEvaluation(false, null, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        "You have already used promo code '" + code + "' the maximum number of times.");
            }
        }
        if (subtotal.compareTo(promo.getMinBookingAmount()) < 0) {
            return new PromoEvaluation(false, null, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    "Minimum fare of Rs " + promo.getMinBookingAmount() + " required for '" + code + "'.");
        }

        BigDecimal discount;
        if (promo.getDiscountType() == PromoCode.DiscountType.PERCENTAGE) {
            discount = subtotal.multiply(promo.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (discount.compareTo(promo.getMaxDiscount()) > 0) {
                discount = promo.getMaxDiscount();
            }
        } else {
            discount = promo.getDiscountValue();
        }
        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }
        discount = discount.setScale(2, RoundingMode.HALF_UP);
        return new PromoEvaluation(true, promo, discount,
                "Promo '" + promo.getCode() + "' applied: saved Rs " + discount);
    }

    @Transactional(readOnly = true)
    public PaymentWalletDtos.ValidatePromoResponse validateForUser(
            PaymentWalletDtos.ValidatePromoRequest req, Long userId) {
        PromoEvaluation eval = evaluate(req.code(), req.subtotalAmount(), userId);
        return new PaymentWalletDtos.ValidatePromoResponse(
                eval.valid(),
                req.code().trim().toUpperCase(),
                eval.discountAmount(),
                eval.message()
        );
    }

    public PromoCode requireValidPromoForBooking(String rawCode, BigDecimal subtotal, Long userId) {
        PromoEvaluation eval = evaluate(rawCode, subtotal, userId);
        if (!eval.valid() || eval.promo() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PROMO", eval.message());
        }
        return promoCodeRepository.findByCodeIgnoreCaseForUpdate(eval.promo().getCode())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PROMO", "Promo code not found."));
    }
}
