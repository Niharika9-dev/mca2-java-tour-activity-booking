package com.hcl.j11.repository;

import com.hcl.j11.entity.Booking;
import com.hcl.j11.entity.enums.BookingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Traveler: My Bookings. */
    @EntityGraph(attributePaths = {"schedule", "schedule.activity", "schedule.activity.operator"})
    List<Booking> findByTraveler_UserIdOrderBySchedule_SlotDateDesc(Long travelerId);

    /** Operator: bookings across all of the operator's activities. */
    @EntityGraph(attributePaths = {"traveler", "schedule", "schedule.activity", "schedule.activity.operator"})
    List<Booking> findBySchedule_Activity_Operator_OperatorIdOrderBySchedule_SlotDateDesc(Long operatorId);

    /** Admin: everything. */
    @EntityGraph(attributePaths = {"traveler", "schedule", "schedule.activity", "schedule.activity.operator"})
    List<Booking> findAllByOrderByCreatedAtDesc();

    /** Operator manifest. */
    @EntityGraph(attributePaths = {"traveler", "schedule", "schedule.activity", "schedule.activity.operator"})
    List<Booking> findBySchedule_ScheduleIdOrderByCreatedAtAsc(Long scheduleId);

    List<Booking> findBySchedule_ScheduleIdAndBookingStatusIn(Long scheduleId, Collection<BookingStatus> statuses);

    @EntityGraph(attributePaths = {"traveler", "schedule", "schedule.activity", "schedule.activity.operator", "schedule.activity.operator.user"})
    Optional<Booking> findWithDetailsByBookingId(Long bookingId);

    Optional<Booking> findByBookingRef(String bookingRef);

    boolean existsByBookingRef(String bookingRef);

    boolean existsBySchedule_Activity_ActivityId(Long activityId);

    long countByBookingStatus(BookingStatus status);

    @Query("SELECT COALESCE(SUM(b.totalAmountInr), 0) FROM Booking b WHERE b.bookingStatus IN :statuses")
    BigDecimal sumTotalByStatusIn(@Param("statuses") Collection<BookingStatus> statuses);
}
