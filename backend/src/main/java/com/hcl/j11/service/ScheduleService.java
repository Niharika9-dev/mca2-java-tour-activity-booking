package com.hcl.j11.service;

import com.hcl.j11.dto.DtoMapper;
import com.hcl.j11.dto.booking.ManifestRowResponse;
import com.hcl.j11.dto.booking.SlotManifestResponse;
import com.hcl.j11.dto.schedule.ScheduleRequest;
import com.hcl.j11.dto.schedule.ScheduleResponse;
import com.hcl.j11.dto.schedule.ScheduleStatusRequest;
import com.hcl.j11.dto.schedule.ScheduleUpdateRequest;
import com.hcl.j11.entity.Activity;
import com.hcl.j11.entity.ActivitySchedule;
import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.CoordinationMessage;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.ApprovalStatus;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.entity.enums.ScheduleStatus;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.BadRequestException;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.exception.ResourceNotFoundException;
import com.hcl.j11.repository.ActivityRepository;
import com.hcl.j11.repository.ActivityScheduleRepository;
import com.hcl.j11.repository.BookingRepository;
import com.hcl.j11.repository.CoordinationMessageRepository;
import com.hcl.j11.repository.UserRepository;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.security.CurrentUser;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ScheduleService {

    private static final Set<ScheduleStatus> TERMINAL = EnumSet.of(ScheduleStatus.COMPLETED, ScheduleStatus.CANCELLED);
    private static final Set<ScheduleStatus> TRAVELER_VISIBLE = EnumSet.of(ScheduleStatus.OPEN, ScheduleStatus.FULL);
    private static final Set<BookingStatus> ACTIVE_BOOKING = EnumSet.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);
    private static final DateTimeFormatter HUMAN_DATE = DateTimeFormatter.ofPattern("EEE, d MMM yyyy");
    private static final int MAX_MESSAGE = 500;

    private final ActivityScheduleRepository scheduleRepository;
    private final ActivityRepository activityRepository;
    private final BookingRepository bookingRepository;
    private final CoordinationMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ActivityService activityService;
    private final PaymentService paymentService;
    private final OperatorLookup operatorLookup;
    private final Clock clock;

    public ScheduleService(ActivityScheduleRepository scheduleRepository, ActivityRepository activityRepository,
                           BookingRepository bookingRepository, CoordinationMessageRepository messageRepository,
                           UserRepository userRepository, ActivityService activityService,
                           PaymentService paymentService, OperatorLookup operatorLookup, Clock clock) {
        this.scheduleRepository = scheduleRepository;
        this.activityRepository = activityRepository;
        this.bookingRepository = bookingRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.activityService = activityService;
        this.paymentService = paymentService;
        this.operatorLookup = operatorLookup;
        this.clock = clock;
    }

    /* ══════════════ Public (traveler slot picker) ══════════════ */

    /** Future OPEN/FULL slots of an approved tour, from {@code from} (default: tomorrow). */
    @Transactional(readOnly = true)
    public List<ScheduleResponse> publicSchedules(Long activityId, LocalDate from) {
        Activity activity = activityRepository.findById(activityId)
                .filter(a -> a.getApprovalStatus() == ApprovalStatus.APPROVED)
                .orElseThrow(() -> new ResourceNotFoundException("Tour " + activityId + " not found"));
        LocalDate tomorrow = today().plusDays(1);
        LocalDate start = from == null || from.isBefore(tomorrow) ? tomorrow : from;
        return scheduleRepository
                .findByActivity_ActivityIdAndSlotDateAfterAndScheduleStatusInOrderBySlotDateAscStartTimeAsc(
                        activity.getActivityId(), start.minusDays(1), TRAVELER_VISIBLE)
                .stream().map(DtoMapper::toSchedule).toList();
    }

    /* ══════════════ Operator / Admin slot management ══════════════ */

    @Transactional(readOnly = true)
    public List<ScheduleResponse> manageableSchedules(Long activityId, AppUserPrincipal principal) {
        activityService.loadManageable(activityId, principal);
        return scheduleRepository
                .findByActivity_ActivityIdAndSlotDateGreaterThanEqualOrderBySlotDateAscStartTimeAsc(activityId, today())
                .stream().map(DtoMapper::toSchedule).toList();
    }

    @Transactional
    public ScheduleResponse create(Long activityId, ScheduleRequest req, AppUserPrincipal principal) {
        Activity activity = activityService.loadManageable(activityId, principal);
        if (activity.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new ConflictException("Slots can only be added once the tour is approved");
        }
        requireFutureDate(req.slotDate());
        if (scheduleRepository.existsByActivity_ActivityIdAndSlotDateAndStartTimeAndScheduleStatusNot(
                activityId, req.slotDate(), req.startTime(), ScheduleStatus.CANCELLED)) {
            throw new ConflictException("A slot already exists for this date and time");
        }
        ActivitySchedule schedule = new ActivitySchedule(activity, req.slotDate(), req.startTime(),
                req.maxCapacity(), req.effectivePriceInr());
        return DtoMapper.toSchedule(scheduleRepository.save(schedule));
    }

    /** Capacity / dynamic price override. {@code activityId} may be null (Angular PATCH /operator/schedules/{id}). */
    @Transactional
    public ScheduleResponse update(Long activityId, Long scheduleId, ScheduleUpdateRequest req, AppUserPrincipal principal) {
        ActivitySchedule s = loadManageable(scheduleId, principal);
        if (activityId != null && !activityId.equals(s.getActivityId())) {
            throw new ResourceNotFoundException("Slot " + scheduleId + " not found for tour " + activityId);
        }
        if (TERMINAL.contains(s.getScheduleStatus())) {
            throw new ConflictException("A " + s.getScheduleStatus().name().toLowerCase() + " slot cannot be edited");
        }
        if (req.maxCapacity() < s.getBookedSeats()) {
            throw new BadRequestException("Capacity cannot be lower than the " + s.getBookedSeats() + " seats already booked");
        }
        s.setMaxCapacity(req.maxCapacity());
        s.setEffectivePriceInr(req.effectivePriceInr());
        if (s.getScheduleStatus() == ScheduleStatus.OPEN || s.getScheduleStatus() == ScheduleStatus.FULL) {
            s.setScheduleStatus(s.getBookedSeats() >= s.getMaxCapacity() ? ScheduleStatus.FULL : ScheduleStatus.OPEN);
        }
        flushWithLock(s);
        return DtoMapper.toSchedule(s);
    }

    /**
     * Trip operational status (slot manifest). Cascades:
     * RESCHEDULED moves the slot; CANCELLED cancels + refunds every active booking;
     * COMPLETED marks confirmed bookings completed. Affected travelers get a coordination message.
     */
    @Transactional
    public ScheduleResponse updateStatus(Long scheduleId, ScheduleStatusRequest req, AppUserPrincipal principal) {
        ActivitySchedule s = loadManageable(scheduleId, principal);
        ScheduleStatus target = req.scheduleStatus();
        if (TERMINAL.contains(s.getScheduleStatus())) {
            throw new ConflictException("This trip is already " + s.getScheduleStatus().name().toLowerCase());
        }
        if (target == s.getScheduleStatus() && target != ScheduleStatus.RESCHEDULED) {
            throw new ConflictException("Trip is already " + target.name());
        }

        List<Booking> active = bookingRepository.findBySchedule_ScheduleIdAndBookingStatusIn(scheduleId, ACTIVE_BOOKING);
        String autoNote = null;

        switch (target) {
            case OPEN -> {
                if (s.getRemainingSeats() <= 0) {
                    throw new ConflictException("All seats are booked - increase capacity before reopening");
                }
                s.setScheduleStatus(ScheduleStatus.OPEN);
            }
            case FULL -> s.setScheduleStatus(ScheduleStatus.FULL);
            case RESCHEDULED -> {
                if (req.newSlotDate() == null || req.newStartTime() == null) {
                    throw new BadRequestException("New date and time are required to reschedule");
                }
                requireFutureDate(req.newSlotDate());
                if (req.newSlotDate().equals(s.getSlotDate()) && req.newStartTime().equals(s.getStartTime())) {
                    throw new BadRequestException("Pick a different date or time to reschedule");
                }
                if (scheduleRepository.existsByActivity_ActivityIdAndSlotDateAndStartTimeAndScheduleStatusNot(
                        s.getActivityId(), req.newSlotDate(), req.newStartTime(), ScheduleStatus.CANCELLED)) {
                    throw new ConflictException("Another slot already exists at the new date and time");
                }
                s.setSlotDate(req.newSlotDate());
                s.setStartTime(req.newStartTime());
                s.setScheduleStatus(ScheduleStatus.RESCHEDULED);
                autoNote = "Your trip has been rescheduled to " + req.newSlotDate().format(HUMAN_DATE)
                        + " at " + req.newStartTime() + ".";
            }
            case COMPLETED -> {
                if (s.getSlotDate().isAfter(today())) {
                    throw new ConflictException("A trip can only be marked completed on or after its date");
                }
                s.setScheduleStatus(ScheduleStatus.COMPLETED);
                active.stream()
                        .filter(b -> b.getBookingStatus() == BookingStatus.CONFIRMED)
                        .forEach(b -> b.setBookingStatus(BookingStatus.COMPLETED));
            }
            case CANCELLED -> {
                s.setScheduleStatus(ScheduleStatus.CANCELLED);
                for (Booking b : active) {
                    s.releaseSeats(b.getParticipantCount());
                    b.cancel();
                    paymentService.refundSuccessful(b);
                }
                autoNote = "Unfortunately this trip has been cancelled by the operator. A full refund has been initiated.";
            }
        }
        flushWithLock(s);

        String note = req.noteToTravelers() == null ? "" : req.noteToTravelers().trim();
        String broadcast = autoNote == null ? note : note.isEmpty() ? autoNote : autoNote + "\n\n" + note;
        if (!broadcast.isEmpty() && !active.isEmpty()) {
            User sender = userRepository.findById(principal.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            String text = broadcast.length() > MAX_MESSAGE ? broadcast.substring(0, MAX_MESSAGE) : broadcast;
            messageRepository.saveAll(active.stream().map(b -> new CoordinationMessage(b, sender, text)).toList());
        }
        return DtoMapper.toSchedule(s);
    }

    /** Printable participant manifest with coordination-thread indicators. */
    @Transactional(readOnly = true)
    public SlotManifestResponse manifest(Long scheduleId, AppUserPrincipal principal) {
        ActivitySchedule s = loadManageable(scheduleId, principal);
        List<Booking> all = bookingRepository.findBySchedule_ScheduleIdOrderByCreatedAtAsc(scheduleId);
        List<Booking> listed = all.stream().filter(b -> b.getBookingStatus() != BookingStatus.CANCELLED).toList();

        Map<Long, List<CoordinationMessage>> threads = listed.isEmpty()
                ? Map.of()
                : messageRepository.findByBooking_BookingIdInOrderBySentAtAsc(
                                listed.stream().map(Booking::getBookingId).toList())
                        .stream().collect(Collectors.groupingBy(CoordinationMessage::getBookingId));

        List<ManifestRowResponse> rows = listed.stream()
                .map(b -> {
                    List<CoordinationMessage> thread = threads.getOrDefault(b.getBookingId(), List.of());
                    boolean awaitingReply = !thread.isEmpty()
                            && thread.get(thread.size() - 1).getSenderRole() == UserRole.TRAVELER;
                    String phone = b.getTraveler().getPhone();
                    return new ManifestRowResponse(DtoMapper.toBooking(b), b.getTraveler().getFullName(),
                            phone == null ? "-" : phone, thread.size(), awaitingReply);
                })
                .sorted(Comparator.comparing(ManifestRowResponse::travelerName))
                .toList();

        int headcount = listed.stream().mapToInt(Booking::getParticipantCount).sum();
        BigDecimal collected = listed.stream()
                .filter(b -> b.getBookingStatus() != BookingStatus.PENDING)
                .map(Booking::getTotalAmountInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new SlotManifestResponse(DtoMapper.toSchedule(s), DtoMapper.toActivity(s.getActivity()), rows,
                all.size() - listed.size(), headcount, collected);
    }

    /* ══════════════ Helpers ══════════════ */

    ActivitySchedule loadManageable(Long scheduleId, AppUserPrincipal principal) {
        CurrentUser.require(principal);
        ActivitySchedule s = scheduleRepository.findWithActivityByScheduleId(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Slot " + scheduleId + " not found"));
        if (!CurrentUser.isAdmin(principal) && !operatorLookup.owns(s.getActivity(), principal)) {
            throw new ResourceNotFoundException("Slot " + scheduleId + " not found");
        }
        return s;
    }

    private void requireFutureDate(LocalDate date) {
        if (!date.isAfter(today())) {
            throw new BadRequestException("Slot date must be in the future");
        }
    }

    private void flushWithLock(ActivitySchedule s) {
        try {
            scheduleRepository.saveAndFlush(s);
        } catch (OptimisticLockingFailureException ex) {
            throw new ConflictException("This slot was just updated by someone else. Please refresh and try again.");
        }
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
