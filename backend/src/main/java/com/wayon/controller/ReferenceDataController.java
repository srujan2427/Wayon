package com.wayon.controller;

import com.wayon.dto.BookingDtos;
import com.wayon.service.CategoryService;
import com.wayon.service.LocationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReferenceDataController {

    private final LocationService locationService;
    private final CategoryService categoryService;

    public ReferenceDataController(LocationService locationService, CategoryService categoryService) {
        this.locationService = locationService;
        this.categoryService = categoryService;
    }

    @GetMapping("/locations")
    public ResponseEntity<List<BookingDtos.LocationDto>> listLocations(
            @RequestParam(name = "q", required = false) String query) {
        return ResponseEntity.ok(locationService.searchLocations(query));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<BookingDtos.CategoryDto>> listCategories() {
        return ResponseEntity.ok(categoryService.getAllActiveCategories());
    }
}
