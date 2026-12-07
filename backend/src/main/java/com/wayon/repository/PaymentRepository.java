package com.wayon.repository;

import com.wayon.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByBookingIdOrderByCreatedAtDesc(Long bookingId);
    Optional<Payment> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);
    boolean existsByBookingIdAndStatus(Long bookingId, Payment.Status status);
    Optional<Payment> findFirstByBookingIdAndStatusOrderByCreatedAtDesc(Long bookingId, Payment.Status status);
}
