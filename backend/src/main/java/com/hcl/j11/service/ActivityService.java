package com.hcl.j11.service;

import com.hcl.j11.dto.DtoMapper;
import com.hcl.j11.dto.activity.ActivityRequest;
import com.hcl.j11.dto.activity.ActivityResponse;
import com.hcl.j11.dto.activity.ModerationItemResponse;
import com.hcl.j11.dto.activity.OperatorTourRowResponse;
import com.hcl.j11.dto.activity.TourDetailResponse;
import com.hcl.j11.entity.Activity;
import com.hcl.j11.entity.ActivitySchedule;
import com.hcl.j11.entity.ItineraryStep;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.enums.ActivityCategory;
import com.hcl.j11.entity.enums.ApprovalStatus;
import com.hcl.j11.entity.enums.ScheduleStatus;
import com.hcl.j11.exception.BadRequestException;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.exception.ForbiddenException;
import com.hcl.j11.exception.ResourceNotFoundException;
import com.hcl.j11.repository.ActivityRepository;
import com.hcl.j11.repository.ActivityScheduleRepository;
import com.hcl.j11.repository.BookingRepository;
import com.hcl.j11.repository.OperatorRepository;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ActivityService {

    private static final Set<ScheduleStatus> LIVE_SLOT = EnumSet.of(ScheduleStatus.OPEN, ScheduleStatus.FULL, ScheduleStatus.RESCHEDULED);

    private final ActivityRepository activityRepository;
    private final OperatorRepository operatorRepository;
    private final ActivityScheduleRepository scheduleRepository;
    private final BookingRepository bookingRepository;
    private final OperatorLookup operatorLookup;
    private final Clock clock;

    public ActivityService(ActivityRepository activityRepository, OperatorRepository operatorRepository,
                           ActivityScheduleRepository scheduleRepository, BookingRepository bookingRepository,
                           OperatorLookup operatorLookup, Clock clock) {
        this.activityRepository = activityRepository;
        this.operatorRepository = operatorRepository;
        this.scheduleRepository = scheduleRepository;
        this.bookingRepository = bookingRepository;
        this.operatorLookup = operatorLookup;
        this.clock = clock;
    }

    /* ══════════════ Public catalog ══════════════ */

    @Transactional(readOnly = true)
    public List<ActivityResponse> searchCatalog(String city, ActivityCategory category, BigDecimal maxPrice,
                                                LocalDate travelDate, String keyword) {
        return activityRepository.searchCatalog(blankToNull(city), category, maxPrice, blankToNull(keyword), travelDate)
                .stream().map(DtoMapper::toActivity).toList();
    }

    @Transactional(readOnly = true)
    public List<String> cities() {
        return activityRepository.findApprovedCities();
    }

    /** Approved tours are public; pending/rejected ones are visible only to their operator and admins. */
    @Transactional(readOnly = true)
    public TourDetailResponse getDetail(Long activityId, AppUserPrincipal principal) {
        Activity activity = activityRepository.findWithOperatorByActivityId(activityId)
                .orElseThrow(() -> notFound(activityId));
        boolean visible = activity.getApprovalStatus() == ApprovalStatus.APPROVED
                || CurrentUser.isAdmin(principal)
                || operatorLookup.owns(activity, principal);
        if (!visible) {
            throw notFound(activityId);
        }
        return DtoMapper.toTourDetail(activity);
    }

    /* ══════════════ Operator / Admin writes ══════════════ */

    @Transactional
    public ActivityResponse create(ActivityRequest req, AppUserPrincipal principal) {
        Operator operator = resolveOwnerForCreate(req, principal);
        Activity activity = new Activity(operator, req.title().trim(), req.description().trim(), req.city().trim(),
                req.category(), req.durationHours(), req.basePriceInr(), req.meetingPoint().trim());
        applyCollections(activity, req);
        return DtoMapper.toActivity(activityRepository.save(activity));
    }

    @Transactional
    public ActivityResponse update(Long activityId, ActivityRequest req, AppUserPrincipal principal) {
        Activity activity = loadManageable(activityId, principal);
        activity.setTitle(req.title().trim());
        activity.setDescription(req.description().trim());
        activity.setCity(req.city().trim());
        activity.setCategory(req.category());
        activity.setDurationHours(req.durationHours());
        activity.setBasePriceInr(req.basePriceInr());
        activity.setMeetingPoint(req.meetingPoint().trim());
        applyCollections(activity, req);
        // A rejected listing edited by its operator is re-submitted for moderation.
        if (activity.getApprovalStatus() == ApprovalStatus.REJECTED && !CurrentUser.isAdmin(principal)) {
            activity.setApprovalStatus(ApprovalStatus.PENDING);
        }
        return DtoMapper.toActivity(activity);
    }

    /** Hard delete is allowed only while no booking references the tour (history must be preserved). */
    @Transactional
    public void delete(Long activityId, AppUserPrincipal principal) {
        Activity activity = loadManageable(activityId, principal);
        if (bookingRepository.existsBySchedule_Activity_ActivityId(activityId)) {
            throw new ConflictException("This tour has bookings and cannot be deleted. Cancel its upcoming slots instead.");
        }
        scheduleRepository.deleteAll(scheduleRepository.findByActivity_ActivityId(activityId));
        activityRepository.delete(activity);
    }

    /** Angular operator dashboard tour list. */
    @Transactional(readOnly = true)
    public List<OperatorTourRowResponse> myTours(AppUserPrincipal principal) {
        Operator operator = operatorLookup.require(principal);
        LocalDate today = LocalDate.now(clock);
        Map<Long, List<ActivitySchedule>> upcomingByActivity = scheduleRepository
                .findByActivity_Operator_OperatorId(operator.getOperatorId()).stream()
                .filter(s -> s.getSlotDate().isAfter(today) && LIVE_SLOT.contains(s.getScheduleStatus()))
                .collect(Collectors.groupingBy(ActivitySchedule::getActivityId));

        return activityRepository.findByOperator_OperatorIdOrderByActivityIdDesc(operator.getOperatorId()).stream()
                .map(a -> {
                    List<ActivitySchedule> upcoming = upcomingByActivity.getOrDefault(a.getActivityId(), List.of());
                    return new OperatorTourRowResponse(
                            DtoMapper.toActivity(a),
                            upcoming.size(),
                            upcoming.stream().mapToLong(ActivitySchedule::getBookedSeats).sum(),
                            DtoMapper.toModerationNote(a));
                })
                .toList();
    }

    /* ══════════════ Admin moderation ══════════════ */

    @Transactional(readOnly = true)
    public List<ModerationItemResponse> moderationQueue(String status) {
        List<Activity> activities = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)
                ? activityRepository.findAllByOrderByActivityIdDesc()
                : activityRepository.findByApprovalStatusOrderByActivityIdDesc(parseApproval(status));
        return activities.stream()
                .map(a -> new ModerationItemResponse(DtoMapper.toActivity(a),
                        DtoMapper.toOperatorProfile(a.getOperator()), DtoMapper.toModerationNote(a)))
                .toList();
    }

    @Transactional
    public ActivityResponse approve(Long activityId) {
        Activity activity = activityRepository.findWithOperatorByActivityId(activityId).orElseThrow(() -> notFound(activityId));
        if (activity.getApprovalStatus() == ApprovalStatus.APPROVED) {
            throw new ConflictException("Listing is already approved");
        }
        if (!activity.getOperator().isVerified()) {
            throw new ConflictException("Verify the operator \"" + activity.getOperator().getBusinessName()
                    + "\" before approving their listings");
        }
        activity.moderate(ApprovalStatus.APPROVED, null);
        return DtoMapper.toActivity(activity);
    }

    @Transactional
    public ActivityResponse reject(Long activityId, String reason) {
        Activity activity = activityRepository.findById(activityId).orElseThrow(() -> notFound(activityId));
        if (activity.getApprovalStatus() == ApprovalStatus.REJECTED) {
            throw new ConflictException("Listing is already rejected");
        }
        activity.moderate(ApprovalStatus.REJECTED, reason.trim());
        return DtoMapper.toActivity(activity);
    }

    /* ══════════════ Shared helpers ══════════════ */

    /** Loads an activity the caller may modify: its owning operator, or any admin. */
    @Transactional(readOnly = true)
    public Activity loadManageable(Long activityId, AppUserPrincipal principal) {
        CurrentUser.require(principal);
        Activity activity = activityRepository.findWithOperatorByActivityId(activityId)
                .orElseThrow(() -> notFound(activityId));
        if (!CurrentUser.isAdmin(principal) && !operatorLookup.owns(activity, principal)) {
            throw new ForbiddenException("You can only manage your own tours");
        }
        return activity;
    }

    private Operator resolveOwnerForCreate(ActivityRequest req, AppUserPrincipal principal) {
        CurrentUser.require(principal);
        if (CurrentUser.isAdmin(principal)) {
            if (req.operatorId() == null) {
                throw new BadRequestException("operatorId is required when an admin creates a tour");
            }
            return operatorRepository.findById(req.operatorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Operator " + req.operatorId() + " not found"));
        }
        return operatorLookup.require(principal);
    }

    private static void applyCollections(Activity activity, ActivityRequest req) {
        if (req.itinerary() != null) {
            activity.replaceItinerary(req.itinerary().stream()
                    .map(s -> new ItineraryStep(s.title().trim(), s.detail().trim()))
                    .toList());
        }
        if (req.inclusions() != null) {
            activity.replaceInclusions(req.inclusions().stream().map(String::trim).toList());
        }
    }

    private static ApprovalStatus parseApproval(String status) {
        try {
            return ApprovalStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("status must be one of PENDING, APPROVED, REJECTED or ALL");
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Tour " + id + " not found");
    }
}
