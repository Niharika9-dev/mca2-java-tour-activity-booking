package com.hcl.j11.controller;

import com.hcl.j11.dto.booking.BookingResponse;
import com.hcl.j11.dto.booking.BookingStatusRequest;
import com.hcl.j11.dto.booking.CreateBookingRequest;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

/**
 * <ul>
 *   <li>POST  /api/v1/bookings               TRAVELER — atomic seat reservation (+ optional instant payment)</li>
 *   <li>GET   /api/v1/bookings               role-filtered (traveler own / operator own tours / admin all)</li>
 *   <li>GET   /api/v1/bookings/me            Angular My Bookings alias</li>
 *   <li>GET   /api/v1/bookings/{id}</li>
 *   <li>PATCH /api/v1/bookings/{id}/status   { bookingStatus } — cancellation restores seats</li>
 *   <li>PATCH /api/v1/bookings/{id}/cancel   Angular alias for status=CANCELLED</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @PreAuthorize("hasRole('TRAVELER')")
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody CreateBookingRequest request,
                                                  @AuthenticationPrincipal AppUserPrincipal principal) {
        BookingResponse created = bookingService.create(request, principal);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.bookingId()).toUri()).body(created);
    }

    @GetMapping({"", "/me"})
    public List<BookingResponse> list(@AuthenticationPrincipal AppUserPrincipal principal) {
        return bookingService.list(principal);
    }

    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return bookingService.get(id, principal);
    }

    @PatchMapping("/{id}/status")
    public BookingResponse updateStatus(@PathVariable Long id, @Valid @RequestBody BookingStatusRequest request,
                                        @AuthenticationPrincipal AppUserPrincipal principal) {
        return bookingService.updateStatus(id, request.bookingStatus(), principal);
    }

    @PatchMapping("/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return bookingService.updateStatus(id, BookingStatus.CANCELLED, principal);
    }
}
