package com.wayon.service;

import com.wayon.dto.AuthDtos;
import com.wayon.entity.User;
import com.wayon.entity.Wallet;
import com.wayon.exception.ApiException;
import com.wayon.repository.UserRepository;
import com.wayon.repository.WalletRepository;
import com.wayon.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            WalletRepository walletRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req) {
        if (!req.password().equals(req.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH",
                    "Password and confirm password do not match.");
        }

        String normalizedEmail = req.email().trim().toLowerCase();
        String normalizedMobile = PhoneUtils.normalizeIndianMobile(req.mobileNumber());
        if (!normalizedMobile.matches("^[6-9]\\d{9}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_MOBILE",
                    "Enter a valid 10-digit Indian mobile number starting with 6-9.");
        }

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_EMAIL",
                    "An account with this email address already exists.");
        }
        if (userRepository.existsByMobileNumber(normalizedMobile)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_MOBILE",
                    "An account with this mobile number already exists.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setMobileNumber(normalizedMobile);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPreferredLanguage("en");
        user.setNotifyRideUpdates(true);
        user.setNotifyPromos(true);
        User saved = userRepository.save(user);

        Wallet wallet = new Wallet();
        wallet.setUser(saved);
        wallet.setBalance(BigDecimal.ZERO.setScale(2));
        wallet.setRewardPoints(50);
        walletRepository.save(wallet);

        String token = jwtService.generateToken(saved);
        return new AuthDtos.AuthResponse(token, jwtService.getExpirationMs(), AuthDtos.UserProfileDto.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        String identifier = req.identifier().trim();
        User user;
        if (identifier.contains("@")) {
            user = userRepository.findByEmailIgnoreCase(identifier.toLowerCase())
                    .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                            "Invalid email/mobile number or password."));
        } else {
            String normalizedMobile = PhoneUtils.normalizeIndianMobile(identifier);
            user = userRepository.findByMobileNumber(normalizedMobile)
                    .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                            "Invalid email/mobile number or password."));
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Invalid email/mobile number or password.");
        }

        String token = jwtService.generateToken(user);
        return new AuthDtos.AuthResponse(token, jwtService.getExpirationMs(), AuthDtos.UserProfileDto.from(user));
    }

    @Transactional
    public void logout(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User account not found."));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
    }
}
