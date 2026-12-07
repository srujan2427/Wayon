package com.wayon.service;

import com.wayon.dto.BookingDtos;
import com.wayon.entity.*;
import com.wayon.exception.ApiException;
import com.wayon.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
public class BookingService {

    private static final Map<Booking.RideStatus, Booking.RideStatus> NEXT_STATUS_MAP = Map.of(
            Booking.RideStatus.DRIVER_ASSIGNED, Booking.RideStatus.DRIVER_ARRIVING,
            Booking.RideStatus.DRIVER_ARRIVING, Booking.RideStatus.DRIVER_ARRIVED,
            Booking.RideStatus.DRIVER_ARRIVED, Booking.RideStatus.RIDE_STARTED,
            Booking.RideStatus.RIDE_STARTED, Booking.RideStatus.RIDE_COMPLETED
    );

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final CategoryService categoryService;
    private final FareService fareService;
    private final DriverDispatchService driverDispatchService;
    private final PromoService promoService;
    private final PromoCodeRepository promoCodeRepository;
    private final PromoRedemptionRepository promoRedemptionRepository;
    private final RideStatusHistoryRepository statusHistoryRepository;
    private final PaymentRepository paymentRepository;
    private final WalletService walletService;

    public BookingService(
            BookingRepository bookingRepository,
            UserRepository userRepository,
            CategoryService categoryService,
            FareService fareService,
            DriverDispatchService driverDispatchService,
            PromoService promoService,
            PromoCodeRepository promoCodeRepository,
            PromoRedemptionRepository promoRedemptionRepository,
            RideStatusHistoryRepository statusHistoryRepository,
            PaymentRepository paymentRepository,
            WalletService walletService) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.categoryService = categoryService;
        this.fareService = fareService;
        this.driverDispatchService = driverDispatchService;
        this.promoService = promoService;
        this.promoCodeRepository = promoCodeRepository;
        this.promoRedemptionRepository = promoRedemptionRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.paymentRepository = paymentRepository;
        this.walletService = walletService;
    }

    @Transactional
    public BookingDtos.BookingResponse createBooking(Long userId, BookingDtos.CreateBookingRequest req) {
        String idempKey = req.idempotencyKey() != null && !req.idempotencyKey().isBlank()
                ? req.idempotencyKey().trim()
                : null;
        if (idempKey != null) {
            Optional<Booking> existing = bookingRepository.findByUserIdAndIdempotencyKey(userId, idempKey);
            if (existing.isPresent()) {
                return toResponse(existing.get());
            }
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        BigDecimal distanceKm = fareService.calculateDistanceKm(
                req.pickupName(), req.pickupLat(), req.pickupLng(),
                req.destinationName(), req.destinationLat(), req.destinationLng()
        );
        int durationMin = fareService.estimateDurationMinutes(distanceKm);

        VehicleCategory category = categoryService.getRequiredByCode(req.categoryCode());

        BookingDtos.CategoryFareItem fareNoPromo = fareService.calculateForCategory(category, distanceKm, durationMin, null, userId);

        PromoCode lockedPromo = null;
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal finalFare = fareNoPromo.finalFare();
        String appliedPromoCode = null;

        if (req.promoCode() != null && !req.promoCode().isBlank()) {
            lockedPromo = promoService.requireValidPromoForBooking(req.promoCode(), fareNoPromo.finalFare(), userId);
            BookingDtos.CategoryFareItem withPromo = fareService.calculateForCategory(
                    category, distanceKm, durationMin, lockedPromo.getCode(), userId);
            discountAmount = withPromo.discountAmount();
            finalFare = withPromo.finalFare();
            appliedPromoCode = lockedPromo.getCode();
        }

        Vehicle assignedVehicle = driverDispatchService.assignAvailableVehicle(category.getId());
        Driver assignedDriver = assignedVehicle.getDriver();

        Booking booking = new Booking();
        booking.setBookingCode(generateBookingCode());
        booking.setUser(user);
        booking.setDriver(assignedDriver);
        booking.setVehicle(assignedVehicle);
        booking.setCategory(category);
        booking.setPickupName(req.pickupName().trim());
        booking.setPickupLat(req.pickupLat());
        booking.setPickupLng(req.pickupLng());
        booking.setDestinationName(req.destinationName().trim());
        booking.setDestinationLat(req.destinationLat());
        booking.setDestinationLng(req.destinationLng());
        booking.setDistanceKm(distanceKm);
        booking.setEstimatedDurationMin(durationMin);
        booking.setBaseFare(fareNoPromo.baseFare());
        booking.setDistanceFare(fareNoPromo.distanceFare());
        booking.setTimeFare(fareNoPromo.timeFare());
        booking.setPlatformFee(fareNoPromo.platformFee());
        booking.setTaxAmount(fareNoPromo.taxAmount());
        booking.setDiscountAmount(discountAmount);
        booking.setFinalFare(finalFare);
        booking.setPromoCode(appliedPromoCode);
        booking.setPaymentMethod(req.paymentMethod());
        booking.setPaymentStatus(Booking.PaymentStatus.PENDING);
        booking.setRideStatus(Booking.RideStatus.DRIVER_ASSIGNED);
        booking.setIdempotencyKey(idempKey);

        Booking saved = bookingRepository.save(booking);

        if (lockedPromo != null) {
            lockedPromo.setTimesUsed(lockedPromo.getTimesUsed() + 1);
            promoCodeRepository.save(lockedPromo);

            PromoRedemption redemption = new PromoRedemption();
            redemption.setPromoCode(lockedPromo);
            redemption.setUser(user);
            redemption.setBooking(saved);
            redemption.setDiscountApplied(discountAmount);
            promoRedemptionRepository.save(redemption);
        }

        recordStatusHistory(saved, Booking.RideStatus.DRIVER_ASSIGNED,
                "Demo driver " + assignedDriver.getFullName() + " assigned (" + assignedVehicle.getRegistrationNumber() + ").");

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.BookingResponse> getUserBookings(Long userId, String statusFilter, String query, String sortDir) {
        List<Booking> bookings = bookingRepository.findByUserIdWithDetails(userId);
        List<Booking> filtered = bookings.stream()
                .filter(b -> matchesStatusFilter(b, statusFilter))
                .filter(b -> matchesSearch(b, query))
                .toList();

        if ("asc".equalsIgnoreCase(sortDir)) {
            filtered = filtered.stream()
                    .sorted(Comparator.comparing(Booking::getCreatedAt))
                    .toList();
        }
        return filtered.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public BookingDtos.BookingResponse getBooking(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findByIdAndUserIdWithDetails(bookingId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Booking record not found."));
        return toResponse(booking);
    }

    @Transactional
    public BookingDtos.BookingResponse updateStatus(Long userId, Long bookingId, BookingDtos.RideStatusUpdateRequest req) {
        Booking booking = bookingRepository.findByIdAndUserIdForUpdate(bookingId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Booking record not found."));

        Booking.RideStatus current = booking.getRideStatus();
        Booking.RideStatus target = req.status();

        if (current == Booking.RideStatus.RIDE_COMPLETED || current == Booking.RideStatus.RIDE_CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "RIDE_ALREADY_CLOSED",
                    "This ride is already " + current.name().toLowerCase().replace('_', ' ') + ".");
        }
        if (target == Booking.RideStatus.RIDE_CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "USE_CANCEL_ENDPOINT",
                    "Use the cancellation endpoint to cancel a ride.");
        }

        Booking.RideStatus expectedNext = NEXT_STATUS_MAP.get(current);
        if (expectedNext != target) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STATUS_TRANSITION",
                    "Cannot transition ride from " + current + " to " + target + ". Expected next status: " + expectedNext + ".");
        }

        booking.setRideStatus(target);
        if (target == Booking.RideStatus.RIDE_COMPLETED) {
            booking.setCompletedAt(Instant.now());
            driverDispatchService.releaseDriver(booking.getDriver().getId(), true);
        }
        Booking saved = bookingRepository.save(booking);

        String note = (req.note() != null && !req.note().isBlank())
                ? req.note().trim()
                : defaultNoteFor(target);
        recordStatusHistory(saved, target, note);

        return toResponse(bookingRepository.findByIdAndUserIdWithDetails(saved.getId(), userId).orElse(saved));
    }

    @Transactional
    public BookingDtos.BookingResponse advanceStatus(Long userId, Long bookingId) {
        Booking booking = bookingRepository.findByIdAndUserIdForUpdate(bookingId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Booking record not found."));
        Booking.RideStatus next = NEXT_STATUS_MAP.get(booking.getRideStatus());
        if (next == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "RIDE_ALREADY_CLOSED",
                    "Ride has already reached a final state (" + booking.getRideStatus() + ").");
        }
        return updateStatus(userId, bookingId, new BookingDtos.RideStatusUpdateRequest(next, null));
    }

    @Transactional
    public BookingDtos.BookingResponse cancelBooking(Long userId, Long bookingId, BookingDtos.CancelBookingRequest req) {
        Booking booking = bookingRepository.findByIdAndUserIdForUpdate(bookingId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
                        "Booking record not found."));

        Booking.RideStatus current = booking.getRideStatus();
        if (current == Booking.RideStatus.RIDE_COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_CANCEL_COMPLETED",
                    "Completed rides cannot be cancelled.");
        }
        if (current == Booking.RideStatus.RIDE_CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ALREADY_CANCELLED",
                    "This ride has already been cancelled.");
        }
        if (current == Booking.RideStatus.RIDE_STARTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_CANCEL_IN_PROGRESS",
                    "Cannot cancel a ride after the trip has started.");
        }

        String reason = (req != null && req.reason() != null && !req.reason().isBlank())
                ? req.reason().trim()
                : "Cancelled by passenger";

        booking.setRideStatus(Booking.RideStatus.RIDE_CANCELLED);
        booking.setCancellationReason(reason);
        booking.setCancelledAt(Instant.now());

        driverDispatchService.releaseDriver(booking.getDriver().getId(), false);

        if (booking.getPaymentStatus() == Booking.PaymentStatus.PAID) {
            Optional<Payment> paidOpt = paymentRepository.findFirstByBookingIdAndStatusOrderByCreatedAtDesc(
                    booking.getId(), Payment.Status.SUCCESS);
            if (booking.getPaymentMethod() == Booking.PaymentMethod.WALLET) {
                walletService.refundForCancelledBooking(userId, booking, booking.getFinalFare());
                paidOpt.ifPresent(p -> {
                    p.setStatus(Payment.Status.REFUNDED);
                    paymentRepository.save(p);
                });
                booking.setPaymentStatus(Booking.PaymentStatus.REFUNDED);
            } else {
                paidOpt.ifPresent(p -> {
                    p.setStatus(Payment.Status.REFUNDED);
                    paymentRepository.save(p);
                });
                booking.setPaymentStatus(Booking.PaymentStatus.REFUNDED);
            }
        } else if (booking.getPaymentStatus() == Booking.PaymentStatus.PENDING) {
            booking.setPaymentStatus(Booking.PaymentStatus.CANCELLED);
        }

        Booking saved = bookingRepository.save(booking);
        recordStatusHistory(saved, Booking.RideStatus.RIDE_CANCELLED, "Ride cancelled: " + reason);

        return toResponse(bookingRepository.findByIdAndUserIdWithDetails(saved.getId(), userId).orElse(saved));
    }

    private boolean matchesStatusFilter(Booking b, String filter) {
        if (filter == null || filter.isBlank() || "ALL".equalsIgnoreCase(filter)) {
            return true;
        }
        return switch (filter.trim().toUpperCase()) {
            case "UPCOMING" -> b.getRideStatus() == Booking.RideStatus.DRIVER_ASSIGNED
                    || b.getRideStatus() == Booking.RideStatus.DRIVER_ARRIVING
                    || b.getRideStatus() == Booking.RideStatus.DRIVER_ARRIVED;
            case "ONGOING" -> b.getRideStatus() == Booking.RideStatus.RIDE_STARTED;
            case "ACTIVE" -> b.getRideStatus() != Booking.RideStatus.RIDE_COMPLETED
                    && b.getRideStatus() != Booking.RideStatus.RIDE_CANCELLED;
            case "COMPLETED" -> b.getRideStatus() == Booking.RideStatus.RIDE_COMPLETED;
            case "CANCELLED" -> b.getRideStatus() == Booking.RideStatus.RIDE_CANCELLED;
            default -> b.getRideStatus().name().equalsIgnoreCase(filter.trim());
        };
    }

    private boolean matchesSearch(Booking b, String query) {
        if (query == null || query.isBlank()) return true;
        String q = query.trim().toLowerCase();
        return b.getBookingCode().toLowerCase().contains(q)
                || b.getPickupName().toLowerCase().contains(q)
                || b.getDestinationName().toLowerCase().contains(q)
                || b.getCategory().getDisplayName().toLowerCase().contains(q)
                || b.getDriver().getFullName().toLowerCase().contains(q);
    }

    private void recordStatusHistory(Booking booking, Booking.RideStatus status, String note) {
        RideStatusHistory h = new RideStatusHistory();
        h.setBooking(booking);
        h.setStatus(status);
        h.setNote(note);
        statusHistoryRepository.save(h);
    }

    private String defaultNoteFor(Booking.RideStatus status) {
        return switch (status) {
            case DRIVER_ASSIGNED -> "Demo driver assigned to your ride.";
            case DRIVER_ARRIVING -> "Driver is on the way to your pickup point (simulated).";
            case DRIVER_ARRIVED -> "Driver has arrived at the pickup point (simulated).";
            case RIDE_STARTED -> "Trip has started toward your destination (simulated).";
            case RIDE_COMPLETED -> "Trip completed successfully.";
            case RIDE_CANCELLED -> "Trip cancelled.";
        };
    }

    private String generateBookingCode() {
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "WYN-" + rand;
    }

    public BookingDtos.BookingResponse toResponse(Booking b) {
        List<BookingDtos.RideStatusHistoryDto> history = statusHistoryRepository
                .findByBookingIdOrderByChangedAtAsc(b.getId())
                .stream()
                .map(BookingDtos.RideStatusHistoryDto::from)
                .toList();

        return new BookingDtos.BookingResponse(
                b.getId(),
                b.getBookingCode(),
                b.getPickupName(),
                b.getPickupLat(),
                b.getPickupLng(),
                b.getDestinationName(),
                b.getDestinationLat(),
                b.getDestinationLng(),
                b.getDistanceKm(),
                b.getEstimatedDurationMin(),
                b.getCategory().getCode(),
                b.getCategory().getDisplayName(),
                b.getCategory().getEtaMinutes(),
                b.getBaseFare(),
                b.getDistanceFare(),
                b.getTimeFare(),
                b.getPlatformFee(),
                b.getTaxAmount(),
                b.getDiscountAmount(),
                b.getFinalFare(),
                b.getPromoCode(),
                b.getPaymentMethod().name(),
                b.getPaymentStatus().name(),
                b.getRideStatus().name(),
                b.getCancellationReason(),
                new BookingDtos.DriverSummaryDto(
                        b.getDriver().getId(),
                        b.getDriver().getFullName(),
                        b.getDriver().getPhone(),
                        b.getDriver().getRating(),
                        b.getDriver().getTotalTrips()
                ),
                new BookingDtos.VehicleSummaryDto(
                        b.getVehicle().getId(),
                        b.getVehicle().getModel(),
                        b.getVehicle().getRegistrationNumber(),
                        b.getVehicle().getColor(),
                        b.getVehicle().getModelYear()
                ),
                history,
                b.getCreatedAt() != null ? b.getCreatedAt().toString() : null,
                b.getCompletedAt() != null ? b.getCompletedAt().toString() : null,
                b.getCancelledAt() != null ? b.getCancelledAt().toString() : null
        );
    }
}
