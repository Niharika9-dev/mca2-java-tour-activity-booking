package com.hcl.j11.controller;

import com.hcl.j11.dto.payment.PaymentResponse;
import com.hcl.j11.dto.payment.ProcessPaymentRequest;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <ul>
 *   <li>POST /api/v1/payments/process               { bookingId, paymentMode } — simulated UPI / CARD / NETBANKING</li>
 *   <li>GET  /api/v1/payments/booking/{bookingId}   payment history</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/process")
    @PreAuthorize("hasAnyRole('TRAVELER','ADMIN')")
    public ResponseEntity<PaymentResponse> process(@Valid @RequestBody ProcessPaymentRequest request,
                                                   @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.process(request, principal));
    }

    @GetMapping("/booking/{bookingId}")
    public List<PaymentResponse> forBooking(@PathVariable Long bookingId, @AuthenticationPrincipal AppUserPrincipal principal) {
        return paymentService.forBooking(bookingId, principal);
    }
}
