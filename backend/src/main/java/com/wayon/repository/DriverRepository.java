package com.wayon.repository;

import com.wayon.entity.Driver;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface DriverRepository extends JpaRepository<Driver, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Driver d WHERE d.id = :id")
    Optional<Driver> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT v.driver FROM Vehicle v WHERE v.category.id = :categoryId AND v.driver.status = 'AVAILABLE' ORDER BY v.driver.rating DESC")
    List<Driver> findAvailableDriversByCategory(@Param("categoryId") Long categoryId);
}
