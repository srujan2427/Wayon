package com.wayon.repository;

import com.wayon.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LocationRepository extends JpaRepository<Location, Long> {
    List<Location> findByActiveTrueOrderByPopularDescNameAsc();
    List<Location> findByActiveTrueAndNameContainingIgnoreCaseOrActiveTrueAndAreaContainingIgnoreCaseOrderByNameAsc(String name, String area);
    Optional<Location> findByNameIgnoreCaseAndActiveTrue(String name);
}
