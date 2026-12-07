package com.wayon.repository;

import com.wayon.entity.TrustedContact;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TrustedContactRepository extends JpaRepository<TrustedContact, Long> {
    List<TrustedContact> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<TrustedContact> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
