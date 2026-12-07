package com.wayon.repository;

import com.wayon.entity.Driver;
import com.wayon.entity.Vehicle;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    Optional<Vehicle> findByDriverId(Long driverId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT v FROM Vehicle v
        JOIN FETCH v.driver d
        JOIN FETCH v.category c
        WHERE c.id = :categoryId AND d.status = :status
        ORDER BY d.rating DESC, d.totalTrips DESC
        """)
    List<Vehicle> findAvailableVehiclesForUpdate(
        @Param("categoryId") Long categoryId,
        @Param("status") Driver.Status status
    );
}
