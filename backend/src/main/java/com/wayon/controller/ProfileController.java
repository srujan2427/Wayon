package com.wayon.controller;

import com.wayon.dto.AuthDtos;
import com.wayon.dto.ProfileSafetyDtos;
import com.wayon.security.SecurityUtils;
import com.wayon.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ResponseEntity<AuthDtos.UserProfileDto> getProfile() {
        return ResponseEntity.ok(profileService.getProfile(SecurityUtils.currentUserId()));
    }

    @PutMapping
    public ResponseEntity<AuthDtos.UserProfileDto> updateProfile(
            @Valid @RequestBody ProfileSafetyDtos.UpdateProfileRequest req) {
        return ResponseEntity.ok(profileService.updateProfile(SecurityUtils.currentUserId(), req));
    }

    @PutMapping("/password")
    public ResponseEntity<Map<String, String>> changePassword(
            @Valid @RequestBody ProfileSafetyDtos.ChangePasswordRequest req) {
        profileService.changePassword(SecurityUtils.currentUserId(), req);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }

    @PutMapping("/preferences")
    public ResponseEntity<AuthDtos.UserProfileDto> updatePreferences(
            @Valid @RequestBody ProfileSafetyDtos.UpdatePreferencesRequest req) {
        return ResponseEntity.ok(profileService.updatePreferences(SecurityUtils.currentUserId(), req));
    }
}
