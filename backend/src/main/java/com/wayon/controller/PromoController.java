package com.wayon.controller;

import com.wayon.dto.PaymentWalletDtos;
import com.wayon.security.SecurityUtils;
import com.wayon.service.PromoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/promos")
public class PromoController {

    private final PromoService promoService;

    public PromoController(PromoService promoService) {
        this.promoService = promoService;
    }

    @GetMapping("/public")
    public ResponseEntity<List<PaymentWalletDtos.PromoCodeDto>> listPublicPromos() {
        return ResponseEntity.ok(promoService.listPublicActivePromos());
    }

    @PostMapping("/validate")
    public ResponseEntity<PaymentWalletDtos.ValidatePromoResponse> validatePromo(
            @Valid @RequestBody PaymentWalletDtos.ValidatePromoRequest req) {
        return ResponseEntity.ok(promoService.validateForUser(req, SecurityUtils.currentUserId()));
    }
}
