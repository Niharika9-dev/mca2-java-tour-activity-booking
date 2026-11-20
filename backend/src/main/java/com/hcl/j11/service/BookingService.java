package com.hcl.j11.service;

import com.hcl.j11.dto.DtoMapper;
import com.hcl.j11.dto.booking.BookingResponse;
import com.hcl.j11.dto.booking.CreateBookingRequest;
import com.hcl.j11.entity.ActivitySchedule;
import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.ApprovalStatus;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.BadRequestException;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.exception.ForbiddenException;
import com.hcl.j11.exception.ResourceNotFoundException;
import com.hcl.j11.repository.ActivityScheduleRepository;
import com.hcl.j11.repository.BookingRepository;
import com.hcl.j11.repository.UserRepository;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.security.CurrentUser;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class BookingService {

    static final String SEATS_TAKEN = "Sorry, those seats were just taken by another traveler. Please refresh availability and try again.";
    private static final String REF_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.ofPattern("yyMMdd");

    private final BookingRepository bookingRepository;
    private final ActivityScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final PaymentService paymentService;
    private final OperatorLookup operatorLookup;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public BookingService(BookingRepository bookingRepository, ActivityScheduleRepository scheduleRepository,
                          UserRepository userRepository, PaymentService paymentService,
                          OperatorLookup operatorLookup, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.scheduleRepository = scheduleRepository;
        this.userRepository = userRepository;
        this.paymentService = paymentService;
        this.operatorLookup = operatorLookup;
        this.clock = clock;
    }

    /**
     * Atomic seat reservation. The schedule row is updated and flushed first: if another
     * transaction changed it since we read it, @Version makes the UPDATE affect 0 rows and
     * Spring raises OptimisticLockingFailureException, which becomes HTTP 409. The whole
     * transaction (booking + payment) then rolls back, so seats are never oversold.
     */
    @Transactional
    public BookingResponse create(CreateBookingRequest req, AppUserPrincipal principal) {
        CurrentUser.require(principal);
        if (principal.getRole() != UserRole.TRAVELER) {
            throw new ForbiddenException("Only travelers can book tours");
        }
        User traveler = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        ActivitySchedule schedule = scheduleRepository.findWithActivityByScheduleId(req.scheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("Slot " + req.scheduleId() + " not found"));

        if (schedule.getActivity().getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new ConflictException("This tour is not available for booking");
        }
        if (!schedule.getSlotDate().isAfter(today())) {
            throw new ConflictException("This slot has already started or passed. Please pick a future date.");
        }

        try {
            schedule.reserveSeats(req.participantCount());
        } catch (IllegalStateException ex) {
            throw new ConflictException(ex.getMessage());
        }
        try {
            scheduleRepository.saveAndFlush(schedule);
        } catch (OptimisticLockingFailureException ex) {
            throw new ConflictException(SEATS_TAKEN);
        }

        BigDecimal total = schedule.getEffectivePriceInr().multiply(BigDecimal.valueOf(req.participantCount()));
        String notes = req.specialNotes() == null || req.specialNotes().isBlank() ? null : req.specialNotes().trim();
        Booking booking = bookingRepository.save(
                new Booking(nextBookingRef(), traveler, schedule, req.participantCount(), total, notes));

        if (req.paymentMode() != null) {
            paymentService.capture(booking, req.paymentMode());   // -> CONFIRMED
        }
        return DtoMapper.toBooking(booking);
    }

    /** Role-filtered list: traveler = own, operator = bookings on own tours, admin = all. */
    @Transactional(readOnly = true)
    public List<BookingResponse> list(AppUserPrincipal principal) {
        CurrentUser.require(principal);
        List<Booking> bookings = switch (principal.getRole()) {
            case TRAVELER -> bookingRepository.findByTraveler_UserIdOrderBySchedule_SlotDateDesc(principal.getUserId());
            case OPERATOR -> {
                Operator operator = operatorLookup.require(principal);
                yield bookingRepository.findBySchedule_Activity_Operator_OperatorIdOrderBySchedule_SlotDateDesc(operator.getOperatorId());
            }
            case ADMIN -> bookingRepository.findAllByOrderByCreatedAtDesc();
        };
        return bookings.stream().map(DtoMapper::toBooking).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse get(Long bookingId, AppUserPrincipal principal) {
        return DtoMapper.toBooking(loadAccessible(bookingId, principal));
    }

    /**
     * Status transitions:
     * CANCELLED (traveler owner / operator owner / admin) - releases seats and refunds payments;
     * CONFIRMED (operator / admin, from PENDING) - e.g. cash collected offline;
     * COMPLETED (operator / admin, from CONFIRMED, on/after the trip date).
     */
    @Transactional
    public BookingResponse updateStatus(Long bookingId, BookingStatus target, AppUserPrincipal principal) {
        Booking booking = loadAccessible(bookingId, principal);
        boolean traveler = principal.getRole() == UserRole.TRAVELER;
        ActivitySchedule schedule = booking.getSchedule();

        switch (target) {
            case CANCELLED -> {
                if (!booking.isActive()) {
                    throw new ConflictException("A " + booking.getBookingStatus().name().toLowerCase() + " booking cannot be cancelled");
                }
                if (traveler && schedule.getSlotDate().isBefore(today())) {
                    throw new ConflictException("Past trips cannot be cancelled");
                }
                schedule.releaseSeats(booking.getParticipantCount());
                booking.cancel();
                paymentService.refundSuccessful(booking);
                try {
                    scheduleRepository.saveAndFlush(schedule);
                } catch (OptimisticLockingFailureException ex) {
                    throw new ConflictException("Seats on this slot were just updated. Please try cancelling again.");
                }
            }
            case CONFIRMED -> {
                if (traveler) {
                    throw new ForbiddenException("Complete the payment to confirm your booking");
                }
                if (booking.getBookingStatus() != BookingStatus.PENDING) {
                    throw new ConflictException("Only pending bookings can be confirmed");
                }
                booking.setBookingStatus(BookingStatus.CONFIRMED);
            }
            case COMPLETED -> {
                if (traveler) {
                    throw new ForbiddenException("Only the operator can mark a trip completed");
                }
                if (booking.getBookingStatus() != BookingStatus.CONFIRMED) {
                    throw new ConflictException("Only confirmed bookings can be completed");
                }
                if (schedule.getSlotDate().isAfter(today())) {
                    throw new ConflictException("A booking can only be completed on or after the trip date");
                }
                booking.setBookingStatus(BookingStatus.COMPLETED);
            }
            case PENDING -> throw new BadRequestException("A booking cannot be moved back to PENDING");
        }
        return DtoMapper.toBooking(booking);
    }

    /**
     * Loads a booking the caller may see: the traveler who made it, the operator who owns
     * the tour, or an admin. Others get 404 so booking IDs cannot be probed.
     */
    @Transactional(readOnly = true)
    public Booking loadAccessible(Long bookingId, AppUserPrincipal principal) {
        CurrentUser.require(principal);
        Booking booking = bookingRepository.findWithDetailsByBookingId(bookingId)
                .orElseThrow(() -> notFound(bookingId));
        boolean allowed = switch (principal.getRole()) {
            case ADMIN -> true;
            case TRAVELER -> booking.getTravelerId().equals(principal.getUserId());
            case OPERATOR -> operatorLookup.owns(booking.getSchedule().getActivity(), principal);
        };
        if (!allowed) {
            throw notFound(bookingId);
        }
        return booking;
    }

    String nextBookingRef() {
        String datePart = today().format(REF_DATE);
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("J11-").append(datePart).append('-');
            for (int i = 0; i < 4; i++) {
                sb.append(REF_ALPHABET.charAt(random.nextInt(REF_ALPHABET.length())));
            }
            String ref = sb.toString();
            if (!bookingRepository.existsByBookingRef(ref)) {
                return ref;
            }
        }
        throw new ConflictException("Could not generate a unique booking reference. Please retry.");
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Booking " + id + " not found");
    }
}
