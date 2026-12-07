package com.wayon.service;

import com.wayon.dto.PaymentWalletDtos;
import com.wayon.entity.Booking;
import com.wayon.entity.Payment;
import com.wayon.exception.ApiException;
import com.wayon.repository.BookingRepository;
import com.wayon.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final WalletService walletService;

    public PaymentService(
            PaymentRepository paymentRepository,
            BookingRepository bookingRepository,
            WalletService walletService) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.walletService = walletService;
    }

    @Transactional
    public PaymentWalletDtos.PaymentResponse processPayment(Long userId, PaymentWalletDtos.ProcessPaymentRequest req) {
        String idempKey = req.idempotencyKey() != null && !req.idempotencyKey().isBlank()
                ? req.idempotencyKey().trim()
                : null;
        if (idempKey != null) {
            Optional<Payment> existing = paymentRepository.findByUserIdAndIdempotencyKey(userId, idempKey);
            if (existing.isPresent()) {
                return PaymentWalletDtos.PaymentResponse.from(existing.get());
            }
        }

        Booking booking = bookingRepository.findByIdAndUserIdForUpdate(req.bookingId(), userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Booking not found for your account."));

        if (booking.getRideStatus() == Booking.RideStatus.RIDE_CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "BOOKING_CANCELLED",
                    "Cannot process payment for a cancelled ride.");
        }

        if (booking.getPaymentStatus() == Booking.PaymentStatus.PAID
                || paymentRepository.existsByBookingIdAndStatus(booking.getId(), Payment.Status.SUCCESS)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_PAYMENT",
                    "Payment has already been completed for booking " + booking.getBookingCode() + ".");
        }

        if (req.simulateFailure()) {
            Payment failed = new Payment();
            failed.setTransactionId(generatePaymentTxId());
            failed.setBooking(booking);
            failed.setUser(booking.getUser());
            failed.setPaymentMethod(req.paymentMethod());
            failed.setAmount(booking.getFinalFare());
            failed.setStatus(Payment.Status.FAILED);
            failed.setFailureReason("Simulated demo payment failure requested for testing.");
            failed.setIdempotencyKey(idempKey);
            Payment savedFail = paymentRepository.save(failed);

            booking.setPaymentMethod(req.paymentMethod());
            booking.setPaymentStatus(Booking.PaymentStatus.FAILED);
            bookingRepository.save(booking);
            return PaymentWalletDtos.PaymentResponse.from(savedFail);
        }

        if (req.paymentMethod() == Booking.PaymentMethod.WALLET) {
            walletService.debitForBooking(userId, booking, idempKey);
        } else {
            walletService.awardRideRewardPoints(userId, 10);
        }

        Payment payment = new Payment();
        payment.setTransactionId(generatePaymentTxId());
        payment.setBooking(booking);
        payment.setUser(booking.getUser());
        payment.setPaymentMethod(req.paymentMethod());
        payment.setAmount(booking.getFinalFare());
        payment.setStatus(Payment.Status.SUCCESS);
        payment.setIdempotencyKey(idempKey);
        Payment saved = paymentRepository.save(payment);

        booking.setPaymentMethod(req.paymentMethod());
        booking.setPaymentStatus(Booking.PaymentStatus.PAID);
        bookingRepository.save(booking);

        return PaymentWalletDtos.PaymentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<PaymentWalletDtos.PaymentResponse> getBookingPayments(Long userId, Long bookingId) {
        bookingRepository.findByIdAndUserIdWithDetails(bookingId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Booking not found."));
        return paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId)
                .stream()
                .map(PaymentWalletDtos.PaymentResponse::from)
                .toList();
    }

    private String generatePaymentTxId() {
        return "PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
