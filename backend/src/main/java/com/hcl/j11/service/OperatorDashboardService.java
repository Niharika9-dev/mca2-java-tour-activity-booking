package com.hcl.j11.service;

import com.hcl.j11.dto.operator.OperatorKpisResponse;
import com.hcl.j11.entity.Activity;
import com.hcl.j11.entity.ActivitySchedule;
import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.enums.ApprovalStatus;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.entity.enums.ScheduleStatus;
import com.hcl.j11.repository.ActivityRepository;
import com.hcl.j11.repository.ActivityScheduleRepository;
import com.hcl.j11.repository.BookingRepository;
import com.hcl.j11.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** KPI strip of the Angular operator dashboard. */
@Service
public class OperatorDashboardService {

    private static final Set<ScheduleStatus> LIVE = EnumSet.of(ScheduleStatus.OPEN, ScheduleStatus.FULL, ScheduleStatus.RESCHEDULED);

    private final ActivityRepository activityRepository;
    private final ActivityScheduleRepository scheduleRepository;
    private final BookingRepository bookingRepository;
    private final OperatorLookup operatorLookup;
    private final Clock clock;

    public OperatorDashboardService(ActivityRepository activityRepository, ActivityScheduleRepository scheduleRepository,
                                    BookingRepository bookingRepository, OperatorLookup operatorLookup, Clock clock) {
        this.activityRepository = activityRepository;
        this.scheduleRepository = scheduleRepository;
        this.bookingRepository = bookingRepository;
        this.operatorLookup = operatorLookup;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public OperatorKpisResponse kpis(AppUserPrincipal principal) {
        Operator operator = operatorLookup.require(principal);
        Long operatorId = operator.getOperatorId();
        LocalDate today = LocalDate.now(clock);

        List<Activity> activities = activityRepository.findByOperator_OperatorIdOrderByActivityIdDesc(operatorId);
        Set<Long> upcomingIds = scheduleRepository.findByActivity_Operator_OperatorId(operatorId).stream()
                .filter(s -> s.getSlotDate().isAfter(today) && LIVE.contains(s.getScheduleStatus()))
                .map(ActivitySchedule::getScheduleId)
                .collect(Collectors.toSet());
        List<Booking> bookings = bookingRepository.findBySchedule_Activity_Operator_OperatorIdOrderBySchedule_SlotDateDesc(operatorId);

        long confirmedTravelers = bookings.stream()
                .filter(b -> b.getBookingStatus() == BookingStatus.CONFIRMED && upcomingIds.contains(b.getScheduleId()))
                .mapToLong(Booking::getParticipantCount)
                .sum();
        BigDecimal revenue = bookings.stream()
                .filter(b -> b.getBookingStatus() == BookingStatus.CONFIRMED || b.getBookingStatus() == BookingStatus.COMPLETED)
                .map(Booking::getTotalAmountInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new OperatorKpisResponse(
                activities.stream().filter(a -> a.getApprovalStatus() == ApprovalStatus.APPROVED).count(),
                activities.stream().filter(a -> a.getApprovalStatus() == ApprovalStatus.PENDING).count(),
                upcomingIds.size(),
                confirmedTravelers,
                revenue);
    }
}
