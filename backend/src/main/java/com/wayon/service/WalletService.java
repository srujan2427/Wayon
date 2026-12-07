package com.wayon.service;

import com.wayon.dto.PaymentWalletDtos;
import com.wayon.entity.Booking;
import com.wayon.entity.User;
import com.wayon.entity.Wallet;
import com.wayon.entity.WalletTransaction;
import com.wayon.exception.ApiException;
import com.wayon.repository.UserRepository;
import com.wayon.repository.WalletRepository;
import com.wayon.repository.WalletTransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository txRepository;
    private final UserRepository userRepository;

    public WalletService(
            WalletRepository walletRepository,
            WalletTransactionRepository txRepository,
            UserRepository userRepository) {
        this.walletRepository = walletRepository;
        this.txRepository = txRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Wallet getOrCreateWallet(Long userId) {
        return walletRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));
            Wallet w = new Wallet();
            w.setUser(user);
            w.setBalance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            w.setRewardPoints(0);
            return walletRepository.save(w);
        });
    }

    @Transactional(readOnly = true)
    public PaymentWalletDtos.WalletSummaryResponse getWalletSummary(Long userId) {
        Wallet wallet = walletRepository.findByUserId(userId).orElse(null);
        if (wallet == null) {
            return new PaymentWalletDtos.WalletSummaryResponse(BigDecimal.ZERO.setScale(2), 0, List.of());
        }
        List<PaymentWalletDtos.WalletTransactionDto> txs = txRepository
                .findByWalletIdOrderByCreatedAtDesc(wallet.getId())
                .stream()
                .map(PaymentWalletDtos.WalletTransactionDto::from)
                .toList();
        return new PaymentWalletDtos.WalletSummaryResponse(wallet.getBalance(), wallet.getRewardPoints(), txs);
    }

    @Transactional
    public PaymentWalletDtos.WalletSummaryResponse topUpSimulated(Long userId, PaymentWalletDtos.WalletTopUpRequest req) {
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseGet(() -> getOrCreateWallet(userId));

        String idempKey = req.idempotencyKey() != null && !req.idempotencyKey().isBlank()
                ? req.idempotencyKey().trim()
                : null;
        if (idempKey != null) {
            Optional<WalletTransaction> existing = txRepository.findByWalletIdAndIdempotencyKey(wallet.getId(), idempKey);
            if (existing.isPresent()) {
                return getWalletSummary(userId);
            }
        }

        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBalance = wallet.getBalance().add(amount).setScale(2, RoundingMode.HALF_UP);
        wallet.setBalance(newBalance);
        walletRepository.save(wallet);

        WalletTransaction tx = new WalletTransaction();
        tx.setTransactionId(generateTxId("WLT"));
        tx.setWallet(wallet);
        tx.setTxType(WalletTransaction.TxType.CREDIT);
        tx.setAmount(amount);
        tx.setBalanceAfter(newBalance);
        tx.setDescription("Simulated demo wallet top-up");
        tx.setIdempotencyKey(idempKey);
        txRepository.save(tx);

        return getWalletSummary(userId);
    }

    @Transactional
    public void debitForBooking(Long userId, Booking booking, String idempotencyKey) {
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseGet(() -> getOrCreateWallet(userId));

        BigDecimal amount = booking.getFinalFare().setScale(2, RoundingMode.HALF_UP);
        if (wallet.getBalance().compareTo(amount) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INSUFFICIENT_WALLET_BALANCE",
                    "Insufficient WAYON Wallet balance (Available: Rs " + wallet.getBalance()
                            + ", Required: Rs " + amount + "). Please add demo funds or choose UPI/Cash.");
        }

        BigDecimal newBalance = wallet.getBalance().subtract(amount).setScale(2, RoundingMode.HALF_UP);
        wallet.setBalance(newBalance);
        wallet.setRewardPoints(wallet.getRewardPoints() + 10);
        walletRepository.save(wallet);

        WalletTransaction tx = new WalletTransaction();
        tx.setTransactionId(generateTxId("WLT"));
        tx.setWallet(wallet);
        tx.setBooking(booking);
        tx.setTxType(WalletTransaction.TxType.DEBIT);
        tx.setAmount(amount);
        tx.setBalanceAfter(newBalance);
        tx.setDescription("Ride payment for " + booking.getBookingCode());
        tx.setIdempotencyKey(idempotencyKey != null ? "DEBIT-" + idempotencyKey : null);
        txRepository.save(tx);
    }

    @Transactional
    public void refundForCancelledBooking(Long userId, Booking booking, BigDecimal refundAmount) {
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseGet(() -> getOrCreateWallet(userId));

        BigDecimal amount = refundAmount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBalance = wallet.getBalance().add(amount).setScale(2, RoundingMode.HALF_UP);
        wallet.setBalance(newBalance);
        walletRepository.save(wallet);

        WalletTransaction tx = new WalletTransaction();
        tx.setTransactionId(generateTxId("WLT"));
        tx.setWallet(wallet);
        tx.setBooking(booking);
        tx.setTxType(WalletTransaction.TxType.REFUND);
        tx.setAmount(amount);
        tx.setBalanceAfter(newBalance);
        tx.setDescription("Refund for cancelled ride " + booking.getBookingCode());
        tx.setIdempotencyKey("REFUND-" + booking.getBookingCode());
        txRepository.save(tx);
    }

    @Transactional
    public void awardRideRewardPoints(Long userId, int points) {
        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseGet(() -> getOrCreateWallet(userId));
        wallet.setRewardPoints(wallet.getRewardPoints() + points);
        walletRepository.save(wallet);
    }

    private String generateTxId(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
