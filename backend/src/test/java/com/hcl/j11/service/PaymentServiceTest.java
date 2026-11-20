package com.hcl.j11.service;

import com.hcl.j11.dto.payment.PaymentResponse;
import com.hcl.j11.dto.payment.ProcessPaymentRequest;
import com.hcl.j11.entity.ActivitySchedule;
import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.Payment;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.ApprovalStatus;
import com.hcl.j11.entity.enums.BookingStatus;
import com.hcl.j11.entity.enums.PaymentMode;
import com.hcl.j11.entity.enums.PaymentStatus;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.repository.BookingRepository;
import com.hcl.j11.repository.OperatorRepository;
import com.hcl.j11.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.hcl.j11.service.TestFixtures.TODAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock PaymentRepository paymentRepository;
    @Mock BookingRepository bookingRepository;
    @Mock OperatorRepository operatorRepository;

    PaymentService service;
    User traveler;
    Booking pending;

    @BeforeEach
    void setUp() {
        service = new PaymentService(paymentRepository, bookingRepository, new OperatorLookup(operatorRepository), TestFixtures.CLOCK);
        traveler = TestFixtures.user(101, "Aarav Sharma", UserRole.TRAVELER);
        User owner = TestFixtures.user(201, "Rakesh Negi", UserRole.OPERATOR);
        ActivitySchedule slot = TestFixtures.schedule(5007,
                TestFixtures.activity(1005, TestFixtures.operator(201, owner, true), ApprovalStatus.APPROVED),
                TODAY.plusDays(7), 12, 2);
        pending = TestFixtures.booking(7003, traveler, slot, 2, BookingStatus.PENDING);
    }

    @Test
    void processingPendingBookingCreatesSuccessfulPaymentAndConfirms() {
        when(bookingRepository.findWithDetailsByBookingId(7003L)).thenReturn(Optional.of(pending));
        when(paymentRepository.existsByTransactionRef(anyString())).thenReturn(false);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponse res = service.process(new ProcessPaymentRequest(7003L, PaymentMode.NETBANKING),
                TestFixtures.principal(traveler));

        assertThat(res.paymentStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(res.bookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(res.amountInr()).isEqualByComparingTo(pending.getTotalAmountInr());
        assertThat(res.transactionRef()).matches("NB-261120-\\d{9}");
        assertThat(res.paidAt()).isNotNull();
    }

    @Test
    void transactionRefPrefixFollowsPaymentMode() {
        when(paymentRepository.existsByTransactionRef(anyString())).thenReturn(false);
        assertThat(service.nextTransactionRef(PaymentMode.UPI)).startsWith("UPI-261120-");
        assertThat(service.nextTransactionRef(PaymentMode.CARD)).startsWith("CRD-261120-");
    }

    @Test
    void alreadyConfirmedBookingCannotBePaidTwice() {
        pending.setBookingStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findWithDetailsByBookingId(7003L)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> service.process(new ProcessPaymentRequest(7003L, PaymentMode.UPI), TestFixtures.principal(traveler)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already paid");
    }

    @Test
    void refundMarksSuccessfulPaymentsRefunded() {
        Payment paid = new Payment(pending, PaymentMode.UPI, pending.getTotalAmountInr(), "UPI-261120-000000001");
        paid.markSuccess();
        when(paymentRepository.findByBooking_BookingIdAndPaymentStatus(7003L, PaymentStatus.SUCCESS)).thenReturn(List.of(paid));

        service.refundSuccessful(pending);

        assertThat(paid.getPaymentStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(paid.getRefundedAt()).isNotNull();
    }
}
