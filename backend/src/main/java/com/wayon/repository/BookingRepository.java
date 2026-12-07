package com.wayon.repository;

import com.wayon.entity.Booking;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
        SELECT b FROM Booking b
        JOIN FETCH b.driver
        JOIN FETCH b.vehicle
        JOIN FETCH b.category
        WHERE b.user.id = :userId
        ORDER BY b.createdAt DESC
        """)
    List<Booking> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("""
        SELECT b FROM Booking b
        JOIN FETCH b.driver
        JOIN FETCH b.vehicle
        JOIN FETCH b.category
        WHERE b.id = :id AND b.user.id = :userId
        """)
    Optional<Booking> findByIdAndUserIdWithDetails(@Param("id") Long id, @Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id AND b.user.id = :userId")
    Optional<Booking> findByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    Optional<Booking> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    long countByUserIdAndRideStatus(Long userId, Booking.RideStatus rideStatus);

    long countByUserId(Long userId);
}
