package com.hcl.j11.entity;

import com.hcl.j11.entity.enums.ActivityCategory;
import com.hcl.j11.entity.enums.ApprovalStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A tour listing (Angular `Activity`). */
@Entity
@Table(name = "activities")
public class Activity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "activity_id")
    private Long activityId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "operator_id", nullable = false)
    private Operator operator;

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @Column(name = "description", nullable = false, length = 1000)
    private String description;

    @Column(name = "city", nullable = false, length = 60)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 20)
    private ActivityCategory category;

    @Column(name = "duration_hours", nullable = false, precision = 4, scale = 1)
    private BigDecimal durationHours;

    @Column(name = "base_price_inr", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePriceInr;

    @Column(name = "meeting_point", nullable = false, length = 200)
    private String meetingPoint;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 10)
    private ApprovalStatus approvalStatus = ApprovalStatus.PENDING;

    @Column(name = "moderation_reason", length = 500)
    private String moderationReason;

    @Column(name = "moderated_at")
    private Instant moderatedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "activity_itinerary_steps", joinColumns = @JoinColumn(name = "activity_id"))
    @OrderColumn(name = "step_order")
    private List<ItineraryStep> itinerary = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "activity_inclusions", joinColumns = @JoinColumn(name = "activity_id"))
    @OrderColumn(name = "item_order")
    @Column(name = "item_text", nullable = false, length = 120)
    private List<String> inclusions = new ArrayList<>();

    protected Activity() {
    }

    public List<ItineraryStep> getItinerary() { return itinerary; }

    public void replaceItinerary(List<ItineraryStep> steps) {
        itinerary.clear();
        itinerary.addAll(steps);
    }

    public List<String> getInclusions() { return inclusions; }

    public void replaceInclusions(List<String> items) {
        inclusions.clear();
        inclusions.addAll(items);
    }

    public Activity(Operator operator, String title, String description, String city, ActivityCategory category,
                    BigDecimal durationHours, BigDecimal basePriceInr, String meetingPoint) {
        this.operator = operator;
        this.title = title;
        this.description = description;
        this.city = city;
        this.category = category;
        this.durationHours = durationHours;
        this.basePriceInr = basePriceInr;
        this.meetingPoint = meetingPoint;
    }

    /** Admin moderation decision; a rejection must carry a reason (DB check constraint). */
    public void moderate(ApprovalStatus decision, String reason) {
        if (decision == ApprovalStatus.REJECTED && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("A rejection reason is required");
        }
        this.approvalStatus = decision;
        this.moderationReason = reason;
        this.moderatedAt = Instant.now();
    }

    public Long getActivityId() { return activityId; }
    public Operator getOperator() { return operator; }
    public Long getOperatorId() { return operator == null ? null : operator.getOperatorId(); }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public ActivityCategory getCategory() { return category; }
    public void setCategory(ActivityCategory category) { this.category = category; }
    public BigDecimal getDurationHours() { return durationHours; }
    public void setDurationHours(BigDecimal durationHours) { this.durationHours = durationHours; }
    public BigDecimal getBasePriceInr() { return basePriceInr; }
    public void setBasePriceInr(BigDecimal basePriceInr) { this.basePriceInr = basePriceInr; }
    public String getMeetingPoint() { return meetingPoint; }
    public void setMeetingPoint(String meetingPoint) { this.meetingPoint = meetingPoint; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(ApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
    public String getModerationReason() { return moderationReason; }
    public Instant getModeratedAt() { return moderatedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Activity other && activityId != null && activityId.equals(other.activityId));
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(Activity.class);
    }
}
