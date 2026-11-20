package com.hcl.j11.service;

import com.hcl.j11.dto.activity.ActivityRequest;
import com.hcl.j11.dto.activity.ActivityResponse;
import com.hcl.j11.dto.activity.ItineraryStepDto;
import com.hcl.j11.dto.activity.TourDetailResponse;
import com.hcl.j11.entity.Activity;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.ActivityCategory;
import com.hcl.j11.entity.enums.ApprovalStatus;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.exception.ForbiddenException;
import com.hcl.j11.exception.ResourceNotFoundException;
import com.hcl.j11.repository.ActivityRepository;
import com.hcl.j11.repository.ActivityScheduleRepository;
import com.hcl.j11.repository.BookingRepository;
import com.hcl.j11.repository.OperatorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock ActivityRepository activityRepository;
    @Mock OperatorRepository operatorRepository;
    @Mock ActivityScheduleRepository scheduleRepository;
    @Mock BookingRepository bookingRepository;

    ActivityService service;
    User ownerUser;
    User otherOperatorUser;
    Operator operator;
    Activity rejected;

    @BeforeEach
    void setUp() {
        service = new ActivityService(activityRepository, operatorRepository, scheduleRepository, bookingRepository,
                new OperatorLookup(operatorRepository), TestFixtures.CLOCK);
        ownerUser = TestFixtures.user(201, "Rakesh Negi", UserRole.OPERATOR);
        otherOperatorUser = TestFixtures.user(202, "Kavita Shekhawat", UserRole.OPERATOR);
        operator = TestFixtures.operator(201, ownerUser, true);
        rejected = TestFixtures.activity(1016, operator, ApprovalStatus.REJECTED);
    }

    private ActivityRequest request() {
        return new ActivityRequest("Night Photography Walk on the Ghats", "Varanasi", ActivityCategory.SIGHTSEEING,
                BigDecimal.valueOf(2), BigDecimal.valueOf(650), "Assi Ghat, Varanasi",
                "Photograph Varanasi after dark with a local photographer, tripod tips included.",
                List.of(new ItineraryStepDto("Assi Ghat", "Meet the photographer")), List.of("Tripod", "Chai"), null);
    }

    @Test
    void editingRejectedTourResubmitsItForReview() {
        when(activityRepository.findWithOperatorByActivityId(1016L)).thenReturn(Optional.of(rejected));

        ActivityResponse res = service.update(1016L, request(), TestFixtures.principal(ownerUser));

        assertThat(res.approvalStatus()).isEqualTo(ApprovalStatus.PENDING);
        assertThat(rejected.getItinerary()).hasSize(1);
        assertThat(rejected.getInclusions()).containsExactly("Tripod", "Chai");
    }

    @Test
    void operatorCannotEditAnotherOperatorsTour() {
        when(activityRepository.findWithOperatorByActivityId(1016L)).thenReturn(Optional.of(rejected));

        assertThatThrownBy(() -> service.update(1016L, request(), TestFixtures.principal(otherOperatorUser)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createdTourStartsPendingForCallingOperator() {
        when(operatorRepository.findByUser_UserId(201L)).thenReturn(Optional.of(operator));
        when(activityRepository.save(any(Activity.class))).thenAnswer(inv -> inv.getArgument(0));

        ActivityResponse res = service.create(request(), TestFixtures.principal(ownerUser));

        assertThat(res.approvalStatus()).isEqualTo(ApprovalStatus.PENDING);
        assertThat(res.operatorId()).isEqualTo(201L);
    }

    @Test
    void approvalRequiresVerifiedOperator() {
        operator.setVerified(false);
        Activity pending = TestFixtures.activity(1014, operator, ApprovalStatus.PENDING);
        when(activityRepository.findWithOperatorByActivityId(1014L)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> service.approve(1014L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Verify the operator");

        operator.setVerified(true);
        assertThat(service.approve(1014L).approvalStatus()).isEqualTo(ApprovalStatus.APPROVED);
        assertThat(pending.getModeratedAt()).isNotNull();
    }

    @Test
    void pendingTourDetailIsHiddenFromPublicButVisibleToOwner() {
        Activity pending = TestFixtures.activity(1014, operator, ApprovalStatus.PENDING);
        when(activityRepository.findWithOperatorByActivityId(1014L)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> service.getDetail(1014L, null)).isInstanceOf(ResourceNotFoundException.class);
        TourDetailResponse detail = service.getDetail(1014L, TestFixtures.principal(ownerUser));
        assertThat(detail.operator().businessName()).isEqualTo("Ganga Trails Adventures");
    }

    @Test
    void tourWithBookingsCannotBeDeleted() {
        Activity approved = TestFixtures.activity(1001, operator, ApprovalStatus.APPROVED);
        when(activityRepository.findWithOperatorByActivityId(1001L)).thenReturn(Optional.of(approved));
        when(bookingRepository.existsBySchedule_Activity_ActivityId(1001L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1001L, TestFixtures.principal(ownerUser)))
                .isInstanceOf(ConflictException.class);
        verify(activityRepository, never()).delete(any());
    }
}
