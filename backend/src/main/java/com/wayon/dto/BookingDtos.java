package com.wayon.dto;

import com.wayon.entity.Booking;
import com.wayon.entity.Location;
import com.wayon.entity.RideStatusHistory;
import com.wayon.entity.VehicleCategory;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class BookingDtos {
    private BookingDtos() {}

    public record LocationDto(
            Long id,
            String name,
            String area,
            String city,
            BigDecimal latitude,
            BigDecimal longitude,
            boolean popular
    ) {
        public static LocationDto from(Location l) {
            return new LocationDto(l.getId(), l.getName(), l.getArea(), l.getCity(), l.getLatitude(), l.getLongitude(), l.isPopular());
        }
    }

    public record CategoryDto(
            Long id,
            String code,
            String displayName,
            String description,
            int capacity,
            int etaMinutes,
            BigDecimal baseFare,
            BigDecimal perKmRate,
            BigDecimal perMinRate,
            BigDecimal platformFee,
            BigDecimal taxRatePct,
            BigDecimal minimumFare
    ) {
        public static CategoryDto from(VehicleCategory c) {
            return new CategoryDto(
                    c.getId(), c.getCode(), c.getDisplayName(), c.getDescription(),
                    c.getCapacity(), c.getEtaMinutes(), c.getBaseFare(),
                    c.getPerKmRate(), c.getPerMinRate(), c.getPlatformFee(),
                    c.getTaxRatePct(), c.getMinimumFare()
            );
        }
    }

    public record FareEstimateRequest(
            @NotBlank(message = "Pickup location is required")
            String pickupName,
            @NotNull(message = "Pickup latitude is required")
            @DecimalMin(value = "-90.0") @DecimalMax(value = "90.0")
            BigDecimal pickupLat,
            @NotNull(message = "Pickup longitude is required")
            @DecimalMin(value = "-180.0") @DecimalMax(value = "180.0")
            BigDecimal pickupLng,

            @NotBlank(message = "Destination location is required")
            String destinationName,
            @NotNull(message = "Destination latitude is required")
            @DecimalMin(value = "-90.0") @DecimalMax(value = "90.0")
            BigDecimal destinationLat,
            @NotNull(message = "Destination longitude is required")
            @DecimalMin(value = "-180.0") @DecimalMax(value = "180.0")
            BigDecimal destinationLng,

            String categoryCode,
            String promoCode
    ) {}

    public record CategoryFareItem(
            String categoryCode,
            String displayName,
            String description,
            int capacity,
            int etaMinutes,
            BigDecimal distanceKm,
            int estimatedDurationMin,
            BigDecimal baseFare,
            BigDecimal distanceFare,
            BigDecimal timeFare,
            BigDecimal platformFee,
            BigDecimal taxAmount,
            BigDecimal discountAmount,
            BigDecimal finalFare,
            String appliedPromoCode,
            String promoMessage,
            boolean promoApplied
    ) {}

    public record FareEstimateResponse(
            String pickupName,
            String destinationName,
            BigDecimal distanceKm,
            int estimatedDurationMin,
            List<CategoryFareItem> categories
    ) {}

    public record CreateBookingRequest(
            @NotBlank(message = "Pickup location is required")
            @Size(max = 180)
            String pickupName,
            @NotNull(message = "Pickup latitude is required")
            @DecimalMin(value = "-90.0") @DecimalMax(value = "90.0")
            BigDecimal pickupLat,
            @NotNull(message = "Pickup longitude is required")
            @DecimalMin(value = "-180.0") @DecimalMax(value = "180.0")
            BigDecimal pickupLng,

            @NotBlank(message = "Destination location is required")
            @Size(max = 180)
            String destinationName,
            @NotNull(message = "Destination latitude is required")
            @DecimalMin(value = "-90.0") @DecimalMax(value = "90.0")
            BigDecimal destinationLat,
            @NotNull(message = "Destination longitude is required")
            @DecimalMin(value = "-180.0") @DecimalMax(value = "180.0")
            BigDecimal destinationLng,

            @NotBlank(message = "Vehicle category is required")
            String categoryCode,

            @NotNull(message = "Payment method is required")
            Booking.PaymentMethod paymentMethod,

            String promoCode,
            String idempotencyKey
    ) {}

    public record DriverSummaryDto(
            Long id,
            String fullName,
            String phone,
            BigDecimal rating,
            int totalTrips
    ) {}

    public record VehicleSummaryDto(
            Long id,
            String model,
            String registrationNumber,
            String color,
            int modelYear
    ) {}

    public record RideStatusHistoryDto(
            String status,
            String note,
            String changedAt
    ) {
        public static RideStatusHistoryDto from(RideStatusHistory h) {
            return new RideStatusHistoryDto(
                    h.getStatus().name(),
                    h.getNote(),
                    h.getChangedAt() != null ? h.getChangedAt().toString() : null
            );
        }
    }

    public record BookingResponse(
            Long id,
            String bookingCode,
            String pickupName,
            BigDecimal pickupLat,
            BigDecimal pickupLng,
            String destinationName,
            BigDecimal destinationLat,
            BigDecimal destinationLng,
            BigDecimal distanceKm,
            int estimatedDurationMin,
            String categoryCode,
            String categoryName,
            int etaMinutes,
            BigDecimal baseFare,
            BigDecimal distanceFare,
            BigDecimal timeFare,
            BigDecimal platformFee,
            BigDecimal taxAmount,
            BigDecimal discountAmount,
            BigDecimal finalFare,
            String promoCode,
            String paymentMethod,
            String paymentStatus,
            String rideStatus,
            String cancellationReason,
            DriverSummaryDto driver,
            VehicleSummaryDto vehicle,
            List<RideStatusHistoryDto> statusHistory,
            String createdAt,
            String completedAt,
            String cancelledAt
    ) {}

    public record RideStatusUpdateRequest(
            @NotNull(message = "Target ride status is required")
            Booking.RideStatus status,
            @Size(max = 255)
            String note
    ) {}

    public record CancelBookingRequest(
            @Size(max = 255)
            String reason
    ) {}
}
