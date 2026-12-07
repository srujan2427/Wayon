package com.wayon.service;

import com.wayon.dto.BookingDtos;
import com.wayon.entity.VehicleCategory;
import com.wayon.exception.ApiException;
import com.wayon.repository.VehicleCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class FareService {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double URBAN_ROAD_FACTOR = 1.28;
    private static final double MIN_TRIP_KM = 0.25;

    private final VehicleCategoryRepository categoryRepository;
    private final PromoService promoService;

    public FareService(VehicleCategoryRepository categoryRepository, PromoService promoService) {
        this.categoryRepository = categoryRepository;
        this.promoService = promoService;
    }

    public BigDecimal calculateDistanceKm(
            String pickupName, BigDecimal pLat, BigDecimal pLng,
            String destName, BigDecimal dLat, BigDecimal dLng) {
        if (pickupName == null || destName == null
                || pickupName.trim().equalsIgnoreCase(destName.trim())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SAME_LOCATION",
                    "Pickup and destination cannot be the same location.");
        }

        double lat1 = Math.toRadians(pLat.doubleValue());
        double lon1 = Math.toRadians(pLng.doubleValue());
        double lat2 = Math.toRadians(dLat.doubleValue());
        double lon2 = Math.toRadians(dLng.doubleValue());

        double dLatRad = lat2 - lat1;
        double dLonRad = lon2 - lon1;

        double a = Math.pow(Math.sin(dLatRad / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLonRad / 2), 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double roadKm = EARTH_RADIUS_KM * c * URBAN_ROAD_FACTOR;

        if (roadKm < MIN_TRIP_KM) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SAME_LOCATION",
                    "Pickup and destination are too close. Please select distinct locations at least 250m apart.");
        }
        return BigDecimal.valueOf(roadKm).setScale(2, RoundingMode.HALF_UP);
    }

    public int estimateDurationMinutes(BigDecimal distanceKm) {
        int mins = (int) Math.round(distanceKm.doubleValue() * 2.8);
        return Math.max(6, mins);
    }

    public BookingDtos.CategoryFareItem calculateForCategory(
            VehicleCategory category,
            BigDecimal distanceKm,
            int durationMin,
            String promoCode,
            Long userId) {

        BigDecimal baseFare = category.getBaseFare().setScale(2, RoundingMode.HALF_UP);
        BigDecimal distanceFare = distanceKm.multiply(category.getPerKmRate()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal timeFare = BigDecimal.valueOf(durationMin).multiply(category.getPerMinRate()).setScale(2, RoundingMode.HALF_UP);

        BigDecimal rideSubtotal = baseFare.add(distanceFare).add(timeFare);
        if (rideSubtotal.compareTo(category.getMinimumFare()) < 0) {
            BigDecimal adjustment = category.getMinimumFare().subtract(rideSubtotal);
            baseFare = baseFare.add(adjustment).setScale(2, RoundingMode.HALF_UP);
            rideSubtotal = category.getMinimumFare().setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal platformFee = category.getPlatformFee().setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxable = rideSubtotal.add(platformFee);
        BigDecimal taxAmount = taxable.multiply(category.getTaxRatePct())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        BigDecimal preDiscountTotal = taxable.add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        PromoService.PromoEvaluation promoEval = promoService.evaluate(promoCode, preDiscountTotal, userId);
        BigDecimal discount = promoEval.valid() ? promoEval.discountAmount() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal finalFare = preDiscountTotal.subtract(discount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        return new BookingDtos.CategoryFareItem(
                category.getCode(),
                category.getDisplayName(),
                category.getDescription(),
                category.getCapacity(),
                category.getEtaMinutes(),
                distanceKm,
                durationMin,
                baseFare,
                distanceFare,
                timeFare,
                platformFee,
                taxAmount,
                discount,
                finalFare,
                promoEval.valid() && promoEval.promo() != null ? promoEval.promo().getCode() : null,
                promoEval.message(),
                promoEval.valid()
        );
    }

    @Transactional(readOnly = true)
    public BookingDtos.FareEstimateResponse estimateAllCategories(BookingDtos.FareEstimateRequest req, Long userId) {
        BigDecimal distanceKm = calculateDistanceKm(
                req.pickupName(), req.pickupLat(), req.pickupLng(),
                req.destinationName(), req.destinationLat(), req.destinationLng()
        );
        int durationMin = estimateDurationMinutes(distanceKm);

        List<VehicleCategory> categories = categoryRepository.findByActiveTrueOrderBySortOrderAsc();
        if (req.categoryCode() != null && !req.categoryCode().isBlank()) {
            categories = categories.stream()
                    .filter(c -> c.getCode().equalsIgnoreCase(req.categoryCode().trim()))
                    .toList();
            if (categories.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CATEGORY",
                        "Requested vehicle category was not found.");
            }
        }

        List<BookingDtos.CategoryFareItem> items = categories.stream()
                .map(c -> calculateForCategory(c, distanceKm, durationMin, req.promoCode(), userId))
                .toList();

        return new BookingDtos.FareEstimateResponse(
                req.pickupName().trim(),
                req.destinationName().trim(),
                distanceKm,
                durationMin,
                items
        );
    }
}
