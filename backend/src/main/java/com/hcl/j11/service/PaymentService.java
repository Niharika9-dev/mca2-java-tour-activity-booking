package com.hcl.j11.service;

import com.hcl.j11.dto.DtoMapper;
import com.hcl.j11.dto.payment.PaymentResponse;
import com.hcl.j11.dto.payment.ProcessPaymentRequest;
import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.Payment;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.entity.enums.PaymentMode;
import com.hcl.j11.entity.enums.PaymentStatus;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.exception.ForbiddenException;
import com.hcl.j11.exception.ResourceNotFoundException;
import com.hcl.j11.repository.BookingRepository;
import com.hcl.j11.repository.PaymentRepository;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Simulated payment gateway (no real money moves). Generates a gateway-style
 * transaction reference per mode (UPI-, CRD-, NB-), marks the payment SUCCESS and
 * confirms the booking.
 */
@Service
public class PaymentService {

    private static final DateTimeFormatter TXN_DATE = DateTimeFormatter.ofPattern("yyMMdd");

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final OperatorLookup operatorLookup;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public PaymentService(PaymentRepository paymentRepository, BookingRepository bookingRepository,
                          OperatorLookup operatorLookup, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.operatorLookup = operatorLookup;
        this.clock = clock;
    }

    /** POST /api/v1/payments/process - the booking's traveler (or an admin) pays a PENDING booking. */
    @Transactional
    public PaymentResponse process(ProcessPaymentRequest req, AppUserPrincipal principal) {
        CurrentUser.require(principal);
        Booking booking = bookingRepository.findWithDetailsByBookingId(req.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + req.bookingId() + " not found"));
        boolean owner = principal.getRole() == UserRole.TRAVELER && booking.getTravelerId().equals(principal.getUserId());
        if (!owner && !CurrentUser.isAdmin(principal)) {
            throw new ResourceNotFoundException("Booking " + req.bookingId() + " not found");
        }
        switch (booking.getBookingStatus()) {
            case PENDING -> { /* ok */ }
            case CONFIRMED, COMPLETED -> throw new ConflictException("This booking is already paid");
            case CANCELLED -> throw new ConflictException("A cancelled booking cannot be paid");
        }
        if (!booking.getSchedule().getSlotDate().isAfter(LocalDate.now(clock))) {
            throw new ConflictException("This trip date has passed; the booking can no longer be paid");
        }
        return DtoMapper.toPayment(capture(booking, req.paymentMode()));
    }

    /** Payment history of a booking (traveler owner, owning operator, admin). */
    @Transactional(readOnly = true)
    public List<PaymentResponse> forBooking(Long bookingId, AppUserPrincipal principal) {
        CurrentUser.require(principal);
        Booking booking = bookingRepository.findWithDetailsByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking " + bookingId + " not found"));
        boolean allowed = CurrentUser.isAdmin(principal)
                || (principal.getRole() == UserRole.TRAVELER && booking.getTravelerId().equals(principal.getUserId()))
                || operatorLookup.owns(booking.getSchedule().getActivity(), principal);
        if (!allowed) {
            throw new ForbiddenException("You cannot view payments for this booking");
        }
        return paymentRepository.findByBooking_BookingIdOrderByCreatedAtDesc(bookingId).stream()
                .map(DtoMapper::toPayment).toList();
    }

    /** Simulates a successful gateway capture and confirms the booking. Must run inside a transaction. */
    Payment capture(Booking booking, PaymentMode mode) {
        Payment payment = new Payment(booking, mode, booking.getTotalAmountInr(), nextTransactionRef(mode));
        payment.markSuccess();
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        return paymentRepository.save(payment);
    }

    /** Refunds every successful payment of a cancelled booking. Must run inside a transaction. */
    void refundSuccessful(Booking booking) {
        paymentRepository.findByBooking_BookingIdAndPaymentStatus(booking.getBookingId(), PaymentStatus.SUCCESS)
                .forEach(Payment::markRefunded);
    }

    String nextTransactionRef(PaymentMode mode) {
        String prefix = switch (mode) {
            case UPI -> "UPI";
            case CARD -> "CRD";
            case NETBANKING -> "NB";
        };
        String datePart = LocalDate.now(clock).format(TXN_DATE);
        for (int attempt = 0; attempt < 10; attempt++) {
            String ref = prefix + "-" + datePart + "-" + String.format("%09d", random.nextInt(1_000_000_000));
            if (!paymentRepository.existsByTransactionRef(ref)) {
                return ref;
            }
        }
        throw new ConflictException("Could not generate a unique transaction reference. Please retry.");
    }
}
