package com.wayon.dto;

import com.wayon.entity.User;
import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @NotBlank(message = "Email address is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 160, message = "Email is too long")
            String email,

            @NotBlank(message = "Indian mobile number is required")
            @Pattern(regexp = "^(\\+91[\\s-]?)?[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number starting with 6-9")
            String mobileNumber,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 72, message = "Password must be at least 8 characters long")
            @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$",
                message = "Password must include uppercase, lowercase, number, and special character"
            )
            String password,

            @NotBlank(message = "Please confirm your password")
            String confirmPassword
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email or mobile number is required")
            String identifier,

            @NotBlank(message = "Password is required")
            String password
    ) {}

    public record UserProfileDto(
            Long id,
            String fullName,
            String email,
            String mobileNumber,
            String preferredLanguage,
            boolean notifyRideUpdates,
            boolean notifyPromos,
            String createdAt
    ) {
        public static UserProfileDto from(User u) {
            return new UserProfileDto(
                    u.getId(),
                    u.getFullName(),
                    u.getEmail(),
                    u.getMobileNumber(),
                    u.getPreferredLanguage(),
                    u.isNotifyRideUpdates(),
                    u.isNotifyPromos(),
                    u.getCreatedAt() != null ? u.getCreatedAt().toString() : null
            );
        }
    }

    public record AuthResponse(
            String token,
            long expiresInMs,
            UserProfileDto user
    ) {}
}
