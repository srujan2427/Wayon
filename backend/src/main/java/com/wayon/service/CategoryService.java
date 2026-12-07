package com.wayon.service;

import com.wayon.dto.BookingDtos;
import com.wayon.entity.VehicleCategory;
import com.wayon.exception.ApiException;
import com.wayon.repository.VehicleCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final VehicleCategoryRepository categoryRepository;

    public CategoryService(VehicleCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.CategoryDto> getAllActiveCategories() {
        return categoryRepository.findByActiveTrueOrderBySortOrderAsc()
                .stream()
                .map(BookingDtos.CategoryDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleCategory getRequiredByCode(String code) {
        if (code == null || code.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CATEGORY", "Vehicle category is required.");
        }
        return categoryRepository.findByCodeIgnoreCaseAndActiveTrue(code.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CATEGORY",
                        "Selected vehicle category is not available."));
    }
}
