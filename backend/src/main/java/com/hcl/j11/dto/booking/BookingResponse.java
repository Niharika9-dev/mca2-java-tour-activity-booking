package com.hcl.j11.dto.booking;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.hcl.j11.entity.enums.ActivityCategory;
import com.hcl.j11.entity.enums.BookingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/** Angular `Booking` + `BookingView` extras (activityId, city, category, startTime, meetingPoint, operatorName). */
public record BookingResponse(
        Long bookingId,
        String bookingRef,
        Long travelerId,
        Long scheduleId,
        String activityTitle,
        LocalDate slotDate,
        int participantCount,
        BigDecimal totalAmountInr,
        BookingStatus bookingStatus,
        String specialNotes,
        Long activityId,
        String city,
        ActivityCategory category,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        String meetingPoint,
        String operatorName,
        Instant createdAt) {
}
