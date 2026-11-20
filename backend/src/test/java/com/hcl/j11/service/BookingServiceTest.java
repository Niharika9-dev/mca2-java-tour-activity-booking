package com.hcl.j11.service;

import com.hcl.j11.dto.booking.BookingResponse;
import com.hcl.j11.dto.booking.CreateBookingRequest;
import com.hcl.j11.entity.Activity;
import com.hcl.j11.entity.ActivitySchedule;
import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.ApprovalStatus;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.entity.enums.PaymentMode;
import com.hcl.j11.entity.enums.ScheduleStatus;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.exception.ForbiddenException;
import com.hcl.j11.exception.ResourceNotFoundException;
import com.hcl.j11.repository.ActivityScheduleRepository;
import com.hcl.j11.repository.BookingRepository;
import com.hcl.j11.repository.OperatorRepository;
import com.hcl.j11.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.Optional;

import static com.hcl.j11.service.TestFixtures.TODAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock BookingRepository bookingRepository;
    @Mock ActivityScheduleRepository scheduleRepository;
    @Mock UserRepository userRepository;
    @Mock OperatorRepository operatorRepository;
    @Mock PaymentService paymentService;

    BookingService service;

    User traveler;
    User otherTraveler;
    Activity rafting;
    ActivitySchedule slot;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookingRepository, scheduleRepository, userRepository, paymentService,
                new OperatorLookup(operatorRepository), TestFixtures.CLOCK);
        traveler = TestFixtures.user(101, "Aarav Sharma", UserRole.TRAVELER);
        otherTraveler = TestFixtures.user(301, "Priya Nair", UserRole.TRAVELER);
        User owner = TestFixtures.user(201, "Rakesh Negi", UserRole.OPERATOR);
        Operator operator = TestFixtures.operator(201, owner, true);
        rafting = TestFixtures.activity(1001, operator, ApprovalStatus.APPROVED);
        slot = TestFixtures.schedule(5001, rafting, TODAY.plusDays(8), 16, 5);
    }

    private void stubCreatePath() {
        when(userRepository.findById(101L)).thenReturn(Optional.of(traveler));
        when(scheduleRepository.findWithActivityByScheduleId(5001L)).thenReturn(Optional.of(slot));
    }

    @Test
    void createReservesSeatsComputesInrTotalAndCapturesPayment() {
        stubCreatePath();
        when(bookingRepository.existsByBookingRef(anyString())).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = service.create(
                new CreateBookingRequest(5001L, 3, "  Vegetarian meals please.  ", PaymentMode.UPI),
                TestFixtures.principal(traveler));

        assertThat(slot.getBookedSeats()).isEqualTo(8);
        assertThat(res.totalAmountInr()).isEqualByComparingTo(BigDecimal.valueOf(6210));
        assertThat(res.participantCount()).isEqualTo(3);
        assertThat(res.specialNotes()).isEqualTo("Vegetarian meals please.");
        assertThat(res.bookingRef()).matches("J11-261120-[A-Z0-9]{4}");
        assertThat(res.activityTitle()).isEqualTo(rafting.getTitle());
        verify(scheduleRepository).saveAndFlush(slot);
        verify(paymentService).capture(any(Booking.class), eq(PaymentMode.UPI));
    }

    @Test
    void createWithoutPaymentModeLeavesBookingPending() {
        stubCreatePath();
        when(bookingRepository.existsByBookingRef(anyString())).thenReturn(false);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse res = service.create(new CreateBookingRequest(5001L, 1, null, null), TestFixtures.principal(traveler));

        assertThat(res.bookingStatus()).isEqualTo(BookingStatus.PENDING);
        verify(paymentService, never()).capture(any(), any());
    }

    @Test
    void createRejectsMoreParticipantsThanRemainingSeats() {
        stubCreatePath();

        assertThatThrownBy(() -> service.create(new CreateBookingRequest(5001L, 12, null, PaymentMode.CARD),
                TestFixtures.principal(traveler)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Only 11 seat(s) left");
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void concurrentUpdateOfTheSlotReturnsConflict() {
        stubCreatePath();
        when(scheduleRepository.saveAndFlush(slot))
                .thenThrow(new ObjectOptimisticLockingFailureException(ActivitySchedule.class, 5001L));

        assertThatThrownBy(() -> service.create(new CreateBookingRequest(5001L, 2, null, PaymentMode.UPI),
                TestFixtures.principal(traveler)))
                .isInstanceOf(ConflictException.class)
                .hasMessage(BookingService.SEATS_TAKEN);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createRejectsUnapprovedTourAndPastSlot() {
        stubCreatePath();
        rafting.setApprovalStatus(ApprovalStatus.PENDING);
        assertThatThrownBy(() -> service.create(new CreateBookingRequest(5001L, 1, null, null), TestFixtures.principal(traveler)))
                .isInstanceOf(ConflictException.class);

        rafting.setApprovalStatus(ApprovalStatus.APPROVED);
        slot.setSlotDate(TODAY);
        assertThatThrownBy(() -> service.create(new CreateBookingRequest(5001L, 1, null, null), TestFixtures.principal(traveler)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already started or passed");
    }

    @Test
    void cancellingReleasesSeatsAndRefunds() {
        Booking booking = TestFixtures.booking(7001, traveler, slot, 2, BookingStatus.CONFIRMED);
        when(bookingRepository.findWithDetailsByBookingId(7001L)).thenReturn(Optional.of(booking));
        int before = slot.getRemainingSeats();

        BookingResponse res = service.updateStatus(7001L, BookingStatus.CANCELLED, TestFixtures.principal(traveler));

        assertThat(res.bookingStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getCancelledAt()).isNotNull();
        assertThat(slot.getRemainingSeats()).isEqualTo(before + 2);
        verify(paymentService).refundSuccessful(booking);
        verify(scheduleRepository).saveAndFlush(slot);
    }

    @Test
    void cancellingFullSlotReopensIt() {
        ActivitySchedule tiny = TestFixtures.schedule(5019, rafting, TODAY.plusDays(16), 1, 1);
        Booking booking = TestFixtures.booking(7016, traveler, tiny, 1, BookingStatus.CONFIRMED);
        when(bookingRepository.findWithDetailsByBookingId(7016L)).thenReturn(Optional.of(booking));
        assertThat(tiny.getScheduleStatus()).isEqualTo(ScheduleStatus.FULL);

        service.updateStatus(7016L, BookingStatus.CANCELLED, TestFixtures.principal(traveler));

        assertThat(tiny.getScheduleStatus()).isEqualTo(ScheduleStatus.OPEN);
    }

    @Test
    void travelerCannotConfirmWithoutPayingOrSeeOthersBookings() {
        Booking pending = TestFixtures.booking(7003, traveler, slot, 2, BookingStatus.PENDING);
        when(bookingRepository.findWithDetailsByBookingId(7003L)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> service.updateStatus(7003L, BookingStatus.CONFIRMED, TestFixtures.principal(traveler)))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.get(7003L, TestFixtures.principal(otherTraveler)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void owningOperatorCanSeeBookingButOtherOperatorCannot() {
        Booking booking = TestFixtures.booking(7001, traveler, slot, 2, BookingStatus.CONFIRMED);
        when(bookingRepository.findWithDetailsByBookingId(7001L)).thenReturn(Optional.of(booking));

        User owner = rafting.getOperator().getUser();
        User stranger = TestFixtures.user(202, "Kavita Shekhawat", UserRole.OPERATOR);

        assertThat(service.get(7001L, TestFixtures.principal(owner)).bookingId()).isEqualTo(7001L);
        assertThatThrownBy(() -> service.get(7001L, TestFixtures.principal(stranger)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
