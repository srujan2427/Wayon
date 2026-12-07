package com.wayon.controller;

import com.wayon.dto.BookingDtos;
import com.wayon.security.SecurityUtils;
import com.wayon.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingDtos.BookingResponse> createBooking(
            @Valid @RequestBody BookingDtos.CreateBookingRequest req) {
        BookingDtos.BookingResponse created = bookingService.createBooking(SecurityUtils.currentUserId(), req);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<BookingDtos.BookingResponse>> listBookings(
            @RequestParam(name = "status", required = false, defaultValue = "ALL") String status,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "sort", required = false, defaultValue = "desc") String sort) {
        return ResponseEntity.ok(
                bookingService.getUserBookings(SecurityUtils.currentUserId(), status, query, sort)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingDtos.BookingResponse> getBooking(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getBooking(SecurityUtils.currentUserId(), id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<BookingDtos.BookingResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody BookingDtos.RideStatusUpdateRequest req) {
        return ResponseEntity.ok(bookingService.updateStatus(SecurityUtils.currentUserId(), id, req));
    }

    @PostMapping("/{id}/advance")
    public ResponseEntity<BookingDtos.BookingResponse> advanceStatus(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.advanceStatus(SecurityUtils.currentUserId(), id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingDtos.BookingResponse> cancelBooking(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid BookingDtos.CancelBookingRequest req) {
        return ResponseEntity.ok(bookingService.cancelBooking(SecurityUtils.currentUserId(), id, req));
    }
}
