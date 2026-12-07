package com.wayon.service;

import com.wayon.dto.BookingDtos;
import com.wayon.entity.Location;
import com.wayon.repository.LocationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LocationService {

    private final LocationRepository locationRepository;

    public LocationService(LocationRepository locationRepository) {
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.LocationDto> searchLocations(String query) {
        List<Location> results;
        if (query == null || query.isBlank()) {
            results = locationRepository.findByActiveTrueOrderByPopularDescNameAsc();
        } else {
            String q = query.trim();
            results = locationRepository
                    .findByActiveTrueAndNameContainingIgnoreCaseOrActiveTrueAndAreaContainingIgnoreCaseOrderByNameAsc(q, q);
        }
        return results.stream().map(BookingDtos.LocationDto::from).toList();
    }
}
