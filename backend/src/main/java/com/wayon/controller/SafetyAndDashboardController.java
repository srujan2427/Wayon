package com.wayon.controller;

import com.wayon.dto.ProfileSafetyDtos;
import com.wayon.security.SecurityUtils;
import com.wayon.service.DashboardService;
import com.wayon.service.SafetyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SafetyAndDashboardController {

    private final SafetyService safetyService;
    private final DashboardService dashboardService;

    public SafetyAndDashboardController(SafetyService safetyService, DashboardService dashboardService) {
        this.safetyService = safetyService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ProfileSafetyDtos.DashboardResponse> getDashboard() {
        return ResponseEntity.ok(dashboardService.getDashboard(SecurityUtils.currentUserId()));
    }

    @GetMapping("/safety/contacts")
    public ResponseEntity<List<ProfileSafetyDtos.TrustedContactDto>> listContacts() {
        return ResponseEntity.ok(safetyService.listContacts(SecurityUtils.currentUserId()));
    }

    @PostMapping("/safety/contacts")
    public ResponseEntity<ProfileSafetyDtos.TrustedContactDto> addContact(
            @Valid @RequestBody ProfileSafetyDtos.TrustedContactRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(safetyService.addContact(SecurityUtils.currentUserId(), req));
    }

    @PutMapping("/safety/contacts/{id}")
    public ResponseEntity<ProfileSafetyDtos.TrustedContactDto> updateContact(
            @PathVariable Long id,
            @Valid @RequestBody ProfileSafetyDtos.TrustedContactRequest req) {
        return ResponseEntity.ok(safetyService.updateContact(SecurityUtils.currentUserId(), id, req));
    }

    @DeleteMapping("/safety/contacts/{id}")
    public ResponseEntity<Map<String, String>> deleteContact(@PathVariable Long id) {
        safetyService.deleteContact(SecurityUtils.currentUserId(), id);
        return ResponseEntity.ok(Map.of("message", "Trusted contact removed."));
    }
}
