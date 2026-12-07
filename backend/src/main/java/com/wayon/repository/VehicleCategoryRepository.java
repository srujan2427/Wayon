package com.wayon.repository;

import com.wayon.entity.VehicleCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VehicleCategoryRepository extends JpaRepository<VehicleCategory, Long> {
    List<VehicleCategory> findByActiveTrueOrderBySortOrderAsc();
    Optional<VehicleCategory> findByCodeIgnoreCaseAndActiveTrue(String code);
}
