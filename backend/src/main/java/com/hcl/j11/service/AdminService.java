package com.hcl.j11.service;

import com.hcl.j11.dto.DtoMapper;
import com.hcl.j11.dto.admin.OperatorAdminResponse;
import com.hcl.j11.dto.admin.PlatformMetricsResponse;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.ApprovalStatus;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.entity.enums.PaymentStatus;
import com.hcl.j11.entity.enums.ScheduleStatus;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.exception.ResourceNotFoundException;
import com.hcl.j11.repository.ActivityRepository;
import com.hcl.j11.repository.ActivityScheduleRepository;
import com.hcl.j11.repository.BookingRepository;
import com.hcl.j11.repository.OperatorRepository;
import com.hcl.j11.repository.PaymentRepository;
import com.hcl.j11.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Operator verification and platform-wide metrics (ROLE_ADMIN). */
@Service
public class AdminService {

    private final OperatorRepository operatorRepository;
    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;
    private final ActivityScheduleRepository scheduleRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final Clock clock;

    public AdminService(OperatorRepository operatorRepository, UserRepository userRepository,
                        ActivityRepository activityRepository, ActivityScheduleRepository scheduleRepository,
                        BookingRepository bookingRepository, PaymentRepository paymentRepository, Clock clock) {
        this.operatorRepository = operatorRepository;
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
        this.scheduleRepository = scheduleRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.clock = clock;
    }

    /** {@code verified} null = all operators. */
    @Transactional(readOnly = true)
    public List<OperatorAdminResponse> operators(Boolean verified) {
        List<Operator> operators = verified == null
                ? operatorRepository.findAllByOrderByOperatorIdAsc()
                : operatorRepository.findByVerifiedOrderByOperatorIdAsc(verified);
        return operators.stream().map(this::toAdminView).toList();
    }

    @Transactional
    public OperatorAdminResponse setVerified(Long operatorId, boolean verified) {
        Operator operator = operatorRepository.findById(operatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Operator " + operatorId + " not found"));
        if (operator.isVerified() == verified) {
            throw new ConflictException("Operator is already " + (verified ? "verified" : "unverified"));
        }
        operator.setVerified(verified);
        return toAdminView(operator);
    }

    @Transactional(readOnly = true)
    public PlatformMetricsResponse metrics() {
        Map<String, Long> activities = new LinkedHashMap<>();
        for (ApprovalStatus s : ApprovalStatus.values()) {
            activities.put(s.name(), activityRepository.countByApprovalStatus(s));
        }
        Map<String, Long> bookings = new LinkedHashMap<>();
        for (BookingStatus s : BookingStatus.values()) {
            bookings.put(s.name(), bookingRepository.countByBookingStatus(s));
        }
        return new PlatformMetricsResponse(
                userRepository.count(),
                userRepository.countByRole(UserRole.TRAVELER),
                userRepository.countByRole(UserRole.OPERATOR),
                operatorRepository.countByVerifiedTrue(),
                activities,
                bookings,
                scheduleRepository.countBySlotDateAfterAndScheduleStatusIn(LocalDate.now(clock),
                        EnumSet.of(ScheduleStatus.OPEN, ScheduleStatus.FULL, ScheduleStatus.RESCHEDULED)),
                bookingRepository.sumTotalByStatusIn(EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.COMPLETED)),
                paymentRepository.sumAmountByStatus(PaymentStatus.REFUNDED));
    }

    private OperatorAdminResponse toAdminView(Operator o) {
        User u = o.getUser();
        Long id = o.getOperatorId();
        return new OperatorAdminResponse(
                DtoMapper.toOperatorProfile(o), u.getUserId(), u.getFullName(), u.getEmail(), u.getPhone(), u.isActive(),
                activityRepository.countByOperator_OperatorId(id),
                activityRepository.countByOperator_OperatorIdAndApprovalStatus(id, ApprovalStatus.APPROVED),
                activityRepository.countByOperator_OperatorIdAndApprovalStatus(id, ApprovalStatus.PENDING),
                o.getCreatedAt());
    }
}
