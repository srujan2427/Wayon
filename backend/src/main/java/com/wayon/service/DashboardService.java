package com.wayon.service;

import com.wayon.dto.AuthDtos;
import com.wayon.dto.BookingDtos;
import com.wayon.dto.PaymentWalletDtos;
import com.wayon.dto.ProfileSafetyDtos;
import com.wayon.entity.Booking;
import com.wayon.repository.BookingRepository;
import com.wayon.repository.TrustedContactRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    private final ProfileService profileService;
    private final WalletService walletService;
    private final BookingService bookingService;
    private final BookingRepository bookingRepository;
    private final TrustedContactRepository trustedContactRepository;
    private final PromoService promoService;

    public DashboardService(
            ProfileService profileService,
            WalletService walletService,
            BookingService bookingService,
            BookingRepository bookingRepository,
            TrustedContactRepository trustedContactRepository,
            PromoService promoService) {
        this.profileService = profileService;
        this.walletService = walletService;
        this.bookingService = bookingService;
        this.bookingRepository = bookingRepository;
        this.trustedContactRepository = trustedContactRepository;
        this.promoService = promoService;
    }

    @Transactional(readOnly = true)
    public ProfileSafetyDtos.DashboardResponse getDashboard(Long userId) {
        AuthDtos.UserProfileDto user = profileService.getProfile(userId);
        PaymentWalletDtos.WalletSummaryResponse wallet = walletService.getWalletSummary(userId);
        long totalRides = bookingRepository.countByUserId(userId);
        long completedRides = bookingRepository.countByUserIdAndRideStatus(userId, Booking.RideStatus.RIDE_COMPLETED);
        long cancelledRides = bookingRepository.countByUserIdAndRideStatus(userId, Booking.RideStatus.RIDE_CANCELLED);
        long activeRides = Math.max(0, totalRides - completedRides - cancelledRides);
        long trustedCount = trustedContactRepository.countByUserId(userId);

        List<BookingDtos.BookingResponse> recentRides = bookingService.getUserBookings(userId, "ALL", null, "desc")
                .stream()
                .limit(5)
                .toList();
        List<PaymentWalletDtos.PromoCodeDto> promos = promoService.listPublicActivePromos();

        return new ProfileSafetyDtos.DashboardResponse(
                user,
                wallet.balance(),
                wallet.rewardPoints(),
                totalRides,
                completedRides,
                activeRides,
                trustedCount,
                recentRides,
                promos
        );
    }
}
