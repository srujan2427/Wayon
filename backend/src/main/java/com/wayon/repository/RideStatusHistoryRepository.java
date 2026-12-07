package com.wayon.repository;

import com.wayon.entity.RideStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RideStatusHistoryRepository extends JpaRepository<RideStatusHistory, Long> {
    List<RideStatusHistory> findByBookingIdOrderByChangedAtAsc(Long bookingId);
}
