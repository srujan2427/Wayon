package com.wayon.dto;

import com.wayon.entity.Booking;
import com.wayon.entity.Payment;
import com.wayon.entity.PromoCode;
import com.wayon.entity.WalletTransaction;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class PaymentWalletDtos {
    private PaymentWalletDtos() {}

    public record ProcessPaymentRequest(
            @NotNull(message = "Booking ID is required")
            Long bookingId,
            @NotNull(message = "Payment method is required")
            Booking.PaymentMethod paymentMethod,
            boolean simulateFailure,
            String idempotencyKey
    ) {}

    public record PaymentResponse(
            Long id,
            String transactionId,
            Long bookingId,
            String bookingCode,
            String paymentMethod,
            BigDecimal amount,
            String status,
            String failureReason,
            String createdAt
    ) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(
                    p.getId(),
                    p.getTransactionId(),
                    p.getBooking().getId(),
                    p.getBooking().getBookingCode(),
                    p.getPaymentMethod().name(),
                    p.getAmount(),
                    p.getStatus().name(),
                    p.getFailureReason(),
                    p.getCreatedAt() != null ? p.getCreatedAt().toString() : null
            );
        }
    }

    public record WalletTopUpRequest(
            @NotNull(message = "Amount is required")
            @DecimalMin(value = "50.00", message = "Minimum simulated top-up is Rs 50")
            @DecimalMax(value = "25000.00", message = "Maximum simulated top-up is Rs 25,000")
            BigDecimal amount,
            String idempotencyKey
    ) {}

    public record WalletTransactionDto(
            Long id,
            String transactionId,
            Long bookingId,
            String txType,
            BigDecimal amount,
            BigDecimal balanceAfter,
            String description,
            String createdAt
    ) {
        public static WalletTransactionDto from(WalletTransaction tx) {
            return new WalletTransactionDto(
                    tx.getId(),
                    tx.getTransactionId(),
                    tx.getBooking() != null ? tx.getBooking().getId() : null,
                    tx.getTxType().name(),
                    tx.getAmount(),
                    tx.getBalanceAfter(),
                    tx.getDescription(),
                    tx.getCreatedAt() != null ? tx.getCreatedAt().toString() : null
            );
        }
    }

    public record WalletSummaryResponse(
            BigDecimal balance,
            int rewardPoints,
            List<WalletTransactionDto> transactions
    ) {}

    public record PromoCodeDto(
            String code,
            String description,
            String discountType,
            BigDecimal discountValue,
            BigDecimal maxDiscount,
            BigDecimal minBookingAmount,
            String expiresAt
    ) {
        public static PromoCodeDto from(PromoCode p) {
            return new PromoCodeDto(
                    p.getCode(),
                    p.getDescription(),
                    p.getDiscountType().name(),
                    p.getDiscountValue(),
                    p.getMaxDiscount(),
                    p.getMinBookingAmount(),
                    p.getExpiresAt() != null ? p.getExpiresAt().toString() : null
            );
        }
    }

    public record ValidatePromoRequest(
            @NotBlank(message = "Promo code is required")
            String code,
            @NotNull(message = "Subtotal amount is required")
            @DecimalMin(value = "0.00")
            BigDecimal subtotalAmount
    ) {}

    public record ValidatePromoResponse(
            boolean valid,
            String code,
            BigDecimal discountAmount,
            String message
    ) {}
}
