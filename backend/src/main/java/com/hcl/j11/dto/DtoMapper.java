package com.hcl.j11.dto;

import com.hcl.j11.dto.activity.ActivityResponse;
import com.hcl.j11.dto.activity.ItineraryStepDto;
import com.hcl.j11.dto.activity.ModerationNoteResponse;
import com.hcl.j11.dto.activity.OperatorProfileResponse;
import com.hcl.j11.dto.activity.TourDetailResponse;
import com.hcl.j11.dto.booking.BookingResponse;
import com.hcl.j11.dto.message.MessageResponse;
import com.hcl.j11.dto.payment.PaymentResponse;
import com.hcl.j11.dto.schedule.ScheduleResponse;
import com.hcl.j11.entity.Activity;
import com.hcl.j11.entity.ActivitySchedule;
import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.CoordinationMessage;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.Payment;

import java.util.Arrays;
import java.util.List;

/** Entity -> JSON DTO mapping. Call inside a transaction (lazy associations). */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static ActivityResponse toActivity(Activity a) {
        return new ActivityResponse(a.getActivityId(), a.getOperatorId(), a.getTitle(), a.getDescription(), a.getCity(),
                a.getCategory(), a.getDurationHours(), a.getBasePriceInr(), a.getMeetingPoint(), a.getApprovalStatus());
    }

    public static OperatorProfileResponse toOperatorProfile(Operator o) {
        List<String> languages = o.getLanguages() == null || o.getLanguages().isBlank()
                ? List.of()
                : Arrays.stream(o.getLanguages().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new OperatorProfileResponse(o.getOperatorId(), o.getBusinessName(), o.getCity(), o.getRating(),
                o.getReviewCount(), o.getOperatingSince(), languages, o.isVerified());
    }

    public static ModerationNoteResponse toModerationNote(Activity a) {
        return a.getModeratedAt() == null
                ? null
                : new ModerationNoteResponse(a.getActivityId(), a.getApprovalStatus(), a.getModerationReason(), a.getModeratedAt());
    }

    public static TourDetailResponse toTourDetail(Activity a) {
        List<ItineraryStepDto> steps = a.getItinerary().stream()
                .map(s -> new ItineraryStepDto(s.getTitle(), s.getDetail()))
                .toList();
        return new TourDetailResponse(toActivity(a), toOperatorProfile(a.getOperator()), steps, List.copyOf(a.getInclusions()));
    }

    public static ScheduleResponse toSchedule(ActivitySchedule s) {
        return new ScheduleResponse(s.getScheduleId(), s.getActivityId(), s.getSlotDate(), s.getStartTime(),
                s.getMaxCapacity(), s.getBookedSeats(), s.getRemainingSeats(), s.getEffectivePriceInr(), s.getScheduleStatus());
    }

    public static BookingResponse toBooking(Booking b) {
        ActivitySchedule s = b.getSchedule();
        Activity a = s.getActivity();
        return new BookingResponse(b.getBookingId(), b.getBookingRef(), b.getTravelerId(), s.getScheduleId(),
                a.getTitle(), s.getSlotDate(), b.getParticipantCount(), b.getTotalAmountInr(), b.getBookingStatus(),
                b.getSpecialNotes(), a.getActivityId(), a.getCity(), a.getCategory(), s.getStartTime(),
                a.getMeetingPoint(), a.getOperator().getBusinessName(), b.getCreatedAt());
    }

    public static MessageResponse toMessage(CoordinationMessage m) {
        return new MessageResponse(m.getMessageId(), m.getBookingId(), m.getSenderName(), m.getSenderRole(),
                m.getMessageText(), m.getSentAt());
    }

    public static PaymentResponse toPayment(Payment p) {
        Booking b = p.getBooking();
        return new PaymentResponse(p.getPaymentId(), b.getBookingId(), b.getBookingRef(), p.getPaymentMode(),
                p.getAmountInr(), p.getPaymentStatus(), p.getTransactionRef(), p.getPaidAt(), p.getRefundedAt(),
                b.getBookingStatus());
    }
}
