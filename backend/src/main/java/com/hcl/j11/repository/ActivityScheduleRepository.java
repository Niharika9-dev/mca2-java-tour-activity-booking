package com.hcl.j11.repository;

import com.hcl.j11.entity.ActivitySchedule;
import com.hcl.j11.entity.enums.ScheduleStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ActivityScheduleRepository extends JpaRepository<ActivitySchedule, Long> {

    /** Traveler slot picker: future slots in the given statuses (OPEN / FULL). */
    List<ActivitySchedule> findByActivity_ActivityIdAndSlotDateAfterAndScheduleStatusInOrderBySlotDateAscStartTimeAsc(
            Long activityId, LocalDate after, Collection<ScheduleStatus> statuses);

    /** Operator slot drawer: everything from a date onward. */
    List<ActivitySchedule> findByActivity_ActivityIdAndSlotDateGreaterThanEqualOrderBySlotDateAscStartTimeAsc(
            Long activityId, LocalDate from);

    List<ActivitySchedule> findByActivity_ActivityId(Long activityId);

    boolean existsByActivity_ActivityIdAndSlotDateAndStartTimeAndScheduleStatusNot(
            Long activityId, LocalDate slotDate, LocalTime startTime, ScheduleStatus excluded);

    @EntityGraph(attributePaths = {"activity", "activity.operator"})
    Optional<ActivitySchedule> findWithActivityByScheduleId(Long scheduleId);

    List<ActivitySchedule> findByActivity_Operator_OperatorId(Long operatorId);

    long countBySlotDateAfterAndScheduleStatusIn(LocalDate after, Collection<ScheduleStatus> statuses);
}
