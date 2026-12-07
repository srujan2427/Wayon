package com.wayon.controller;

import com.wayon.dto.PaymentWalletDtos;
import com.wayon.security.SecurityUtils;
import com.wayon.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public ResponseEntity<PaymentWalletDtos.PaymentResponse> processPayment(
            @Valid @RequestBody PaymentWalletDtos.ProcessPaymentRequest req) {
        return ResponseEntity.ok(paymentService.processPayment(SecurityUtils.currentUserId(), req));
    }

    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<List<PaymentWalletDtos.PaymentResponse>> getBookingPayments(@PathVariable Long bookingId) {
        return ResponseEntity.ok(paymentService.getBookingPayments(SecurityUtils.currentUserId(), bookingId));
    }
}
