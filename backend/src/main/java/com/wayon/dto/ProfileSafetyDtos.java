package com.wayon.dto;

import com.wayon.entity.TrustedContact;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class ProfileSafetyDtos {
    private ProfileSafetyDtos() {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @NotBlank(message = "Email address is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 160)
            String email,

            @NotBlank(message = "Indian mobile number is required")
            @Pattern(regexp = "^(\\+91[\\s-]?)?[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number starting with 6-9")
            String mobileNumber
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required")
            String currentPassword,

            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 72, message = "Password must be at least 8 characters long")
            @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$",
                message = "Password must include uppercase, lowercase, number, and special character"
            )
            String newPassword,

            @NotBlank(message = "Please confirm your new password")
            String confirmPassword
    ) {}

    public record UpdatePreferencesRequest(
            @Pattern(regexp = "^(en|kn)$", message = "Supported languages are 'en' and 'kn'")
            String preferredLanguage,
            Boolean notifyRideUpdates,
            Boolean notifyPromos
    ) {}

    public record TrustedContactRequest(
            @NotBlank(message = "Contact name is required")
            @Size(min = 2, max = 120)
            String name,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^(\\+91[\\s-]?)?[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number starting with 6-9")
            String phone,

            @NotBlank(message = "Relationship is required")
            @Size(min = 2, max = 60)
            String relationship
    ) {}

    public record TrustedContactDto(
            Long id,
            String name,
            String phone,
            String relationship,
            String createdAt
    ) {
        public static TrustedContactDto from(TrustedContact tc) {
            return new TrustedContactDto(
                    tc.getId(),
                    tc.getName(),
                    tc.getPhone(),
                    tc.getRelationship(),
                    tc.getCreatedAt() != null ? tc.getCreatedAt().toString() : null
            );
        }
    }

    public record DashboardResponse(
            AuthDtos.UserProfileDto user,
            BigDecimal walletBalance,
            int rewardPoints,
            long totalRides,
            long completedRides,
            long activeRides,
            long trustedContactsCount,
            List<BookingDtos.BookingResponse> recentRides,
            List<PaymentWalletDtos.PromoCodeDto> promos
    ) {}
}
