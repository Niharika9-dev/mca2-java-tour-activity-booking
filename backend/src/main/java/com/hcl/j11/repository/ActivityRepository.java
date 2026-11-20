package com.hcl.j11.repository;

import com.hcl.j11.entity.Activity;
import com.hcl.j11.entity.enums.ActivityCategory;
import com.hcl.j11.entity.enums.ApprovalStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    /**
     * Public catalog (Angular TourCatalog): destination city, category, max INR price,
     * travel date (has an OPEN slot that day) and free-text keyword. Null params are ignored.
     */
    @Query("""
            SELECT a FROM Activity a
             WHERE a.approvalStatus = com.hcl.j11.entity.enums.ApprovalStatus.APPROVED
               AND (:city IS NULL OR LOWER(a.city) = LOWER(:city))
               AND (:category IS NULL OR a.category = :category)
               AND (:maxPrice IS NULL OR a.basePriceInr <= :maxPrice)
               AND (:keyword IS NULL
                    OR LOWER(a.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    OR LOWER(a.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    OR LOWER(a.city) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    OR LOWER(a.meetingPoint) LIKE LOWER(CONCAT('%', :keyword, '%')))
               AND (:travelDate IS NULL OR EXISTS (
                    SELECT 1 FROM ActivitySchedule s
                     WHERE s.activity = a
                       AND s.slotDate = :travelDate
                       AND s.scheduleStatus = com.hcl.j11.entity.enums.ScheduleStatus.OPEN))
             ORDER BY a.activityId
            """)
    List<Activity> searchCatalog(@Param("city") String city,
                                 @Param("category") ActivityCategory category,
                                 @Param("maxPrice") BigDecimal maxPrice,
                                 @Param("keyword") String keyword,
                                 @Param("travelDate") LocalDate travelDate);

    @Query("SELECT DISTINCT a.city FROM Activity a WHERE a.approvalStatus = com.hcl.j11.entity.enums.ApprovalStatus.APPROVED ORDER BY a.city")
    List<String> findApprovedCities();

    @EntityGraph(attributePaths = {"operator", "operator.user"})
    Optional<Activity> findWithOperatorByActivityId(Long activityId);

    List<Activity> findByOperator_OperatorIdOrderByActivityIdDesc(Long operatorId);

    @EntityGraph(attributePaths = {"operator"})
    List<Activity> findByApprovalStatusOrderByActivityIdDesc(ApprovalStatus approvalStatus);

    @EntityGraph(attributePaths = {"operator"})
    List<Activity> findAllByOrderByActivityIdDesc();

    long countByOperator_OperatorId(Long operatorId);

    long countByOperator_OperatorIdAndApprovalStatus(Long operatorId, ApprovalStatus approvalStatus);

    long countByApprovalStatus(ApprovalStatus approvalStatus);
}
