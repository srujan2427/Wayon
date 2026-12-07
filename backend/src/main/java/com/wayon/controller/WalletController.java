package com.wayon.controller;

import com.wayon.dto.PaymentWalletDtos;
import com.wayon.security.SecurityUtils;
import com.wayon.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    public ResponseEntity<PaymentWalletDtos.WalletSummaryResponse> getWallet() {
        return ResponseEntity.ok(walletService.getWalletSummary(SecurityUtils.currentUserId()));
    }

    @PostMapping("/topup")
    public ResponseEntity<PaymentWalletDtos.WalletSummaryResponse> topUp(
            @Valid @RequestBody PaymentWalletDtos.WalletTopUpRequest req) {
        return ResponseEntity.ok(walletService.topUpSimulated(SecurityUtils.currentUserId(), req));
    }
}
