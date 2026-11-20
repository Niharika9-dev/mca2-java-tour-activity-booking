package com.hcl.j11.controller;

import com.hcl.j11.dto.activity.ActivityRequest;
import com.hcl.j11.dto.activity.ActivityResponse;
import com.hcl.j11.dto.activity.OperatorTourRowResponse;
import com.hcl.j11.dto.booking.BookingResponse;
import com.hcl.j11.dto.booking.SlotManifestResponse;
import com.hcl.j11.dto.operator.OperatorKpisResponse;
import com.hcl.j11.dto.schedule.ScheduleRequest;
import com.hcl.j11.dto.schedule.ScheduleResponse;
import com.hcl.j11.dto.schedule.ScheduleStatusRequest;
import com.hcl.j11.dto.schedule.ScheduleUpdateRequest;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.service.ActivityService;
import com.hcl.j11.service.BookingService;
import com.hcl.j11.service.OperatorDashboardService;
import com.hcl.j11.service.ScheduleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Operator workspace — exactly the endpoints named in the Angular OperatorAdminService:
 * <ul>
 *   <li>GET   /api/v1/operator/dashboard/kpis</li>
 *   <li>GET   /api/v1/operator/activities          (OperatorTourRow[])</li>
 *   <li>POST  /api/v1/operator/activities          PUT /api/v1/operator/activities/{id}</li>
 *   <li>GET   /api/v1/operator/activities/{id}/schedules   POST same</li>
 *   <li>PATCH /api/v1/operator/schedules/{id}               capacity / price</li>
 *   <li>PATCH /api/v1/operator/schedules/{id}/status        trip status cascade</li>
 *   <li>GET   /api/v1/operator/schedules/{id}/manifest</li>
 *   <li>GET   /api/v1/operator/bookings</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/operator")
@PreAuthorize("hasRole('OPERATOR')")
public class OperatorController {

    private final ActivityService activityService;
    private final ScheduleService scheduleService;
    private final BookingService bookingService;
    private final OperatorDashboardService dashboardService;

    public OperatorController(ActivityService activityService, ScheduleService scheduleService,
                              BookingService bookingService, OperatorDashboardService dashboardService) {
        this.activityService = activityService;
        this.scheduleService = scheduleService;
        this.bookingService = bookingService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard/kpis")
    public OperatorKpisResponse kpis(@AuthenticationPrincipal AppUserPrincipal principal) {
        return dashboardService.kpis(principal);
    }

    @GetMapping("/activities")
    public List<OperatorTourRowResponse> myTours(@AuthenticationPrincipal AppUserPrincipal principal) {
        return activityService.myTours(principal);
    }

    @PostMapping("/activities")
    public ResponseEntity<ActivityResponse> createTour(@Valid @RequestBody ActivityRequest request,
                                                       @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(activityService.create(request, principal));
    }

    @PutMapping("/activities/{id}")
    public ActivityResponse updateTour(@PathVariable Long id, @Valid @RequestBody ActivityRequest request,
                                       @AuthenticationPrincipal AppUserPrincipal principal) {
        return activityService.update(id, request, principal);
    }

    @GetMapping("/activities/{id}/schedules")
    public List<ScheduleResponse> tourSchedules(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return scheduleService.manageableSchedules(id, principal);
    }

    @PostMapping("/activities/{id}/schedules")
    public ResponseEntity<ScheduleResponse> addSchedule(@PathVariable Long id, @Valid @RequestBody ScheduleRequest request,
                                                        @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduleService.create(id, request, principal));
    }

    @PatchMapping("/schedules/{id}")
    public ScheduleResponse updateSchedule(@PathVariable Long id, @Valid @RequestBody ScheduleUpdateRequest request,
                                           @AuthenticationPrincipal AppUserPrincipal principal) {
        return scheduleService.update(null, id, request, principal);
    }

    @PatchMapping("/schedules/{id}/status")
    public ScheduleResponse updateScheduleStatus(@PathVariable Long id, @Valid @RequestBody ScheduleStatusRequest request,
                                                 @AuthenticationPrincipal AppUserPrincipal principal) {
        return scheduleService.updateStatus(id, request, principal);
    }

    @GetMapping("/schedules/{id}/manifest")
    public SlotManifestResponse manifest(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return scheduleService.manifest(id, principal);
    }

    @GetMapping("/bookings")
    public List<BookingResponse> bookings(@AuthenticationPrincipal AppUserPrincipal principal) {
        return bookingService.list(principal);
    }
}
