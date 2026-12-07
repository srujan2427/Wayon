package com.wayon.controller;

import com.wayon.dto.BookingDtos;
import com.wayon.security.WayonUserPrincipal;
import com.wayon.service.FareService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fares")
public class FareController {

    private final FareService fareService;

    public FareController(FareService fareService) {
        this.fareService = fareService;
    }

    @PostMapping("/estimate")
    public ResponseEntity<BookingDtos.FareEstimateResponse> estimate(
            @Valid @RequestBody BookingDtos.FareEstimateRequest req) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long userId = (auth != null && auth.getPrincipal() instanceof WayonUserPrincipal p) ? p.getId() : null;
        return ResponseEntity.ok(fareService.estimateAllCategories(req, userId));
    }
}
