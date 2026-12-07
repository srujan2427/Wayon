package com.wayon.service;

import com.wayon.dto.AuthDtos;
import com.wayon.dto.ProfileSafetyDtos;
import com.wayon.entity.User;
import com.wayon.exception.ApiException;
import com.wayon.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserProfileDto getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
        return AuthDtos.UserProfileDto.from(user);
    }

    @Transactional
    public AuthDtos.UserProfileDto updateProfile(Long userId, ProfileSafetyDtos.UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        String email = req.email().trim().toLowerCase();
        String mobile = PhoneUtils.normalizeIndianMobile(req.mobileNumber());
        if (!mobile.matches("^[6-9]\\d{9}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_MOBILE",
                    "Enter a valid 10-digit Indian mobile number starting with 6-9.");
        }

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, userId)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_EMAIL",
                    "Another account is already using this email address.");
        }
        if (userRepository.existsByMobileNumberAndIdNot(mobile, userId)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_MOBILE",
                    "Another account is already using this mobile number.");
        }

        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setMobileNumber(mobile);
        return AuthDtos.UserProfileDto.from(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ProfileSafetyDtos.ChangePasswordRequest req) {
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH",
                    "New password and confirm password do not match.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INCORRECT_PASSWORD",
                    "Your current password is incorrect.");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SAME_PASSWORD",
                    "New password must be different from your current password.");
        }

        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }

    @Transactional
    public AuthDtos.UserProfileDto updatePreferences(Long userId, ProfileSafetyDtos.UpdatePreferencesRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        if (req.preferredLanguage() != null) {
            user.setPreferredLanguage(req.preferredLanguage());
        }
        if (req.notifyRideUpdates() != null) {
            user.setNotifyRideUpdates(req.notifyRideUpdates());
        }
        if (req.notifyPromos() != null) {
            user.setNotifyPromos(req.notifyPromos());
        }
        return AuthDtos.UserProfileDto.from(userRepository.save(user));
    }
}
