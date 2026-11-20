package com.hcl.j11.controller;

import com.hcl.j11.dto.schedule.ScheduleRequest;
import com.hcl.j11.dto.schedule.ScheduleResponse;
import com.hcl.j11.dto.schedule.ScheduleUpdateRequest;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.service.ScheduleService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * <ul>
 *   <li>GET  /api/v1/activities/{activityId}/schedules?from=   public slot picker (future OPEN/FULL)</li>
 *   <li>GET  /api/v1/activities/{activityId}/schedules/manage  owning OPERATOR / ADMIN (all from today)</li>
 *   <li>POST /api/v1/activities/{activityId}/schedules          owning OPERATOR / ADMIN</li>
 *   <li>PUT  /api/v1/activities/{activityId}/schedules/{scheduleId}  capacity / dynamic price</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/activities/{activityId}/schedules")
public class ScheduleController {

    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @GetMapping
    public List<ScheduleResponse> publicSchedules(
            @PathVariable Long activityId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from) {
        return scheduleService.publicSchedules(activityId, from);
    }

    @GetMapping("/manage")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public List<ScheduleResponse> manageable(@PathVariable Long activityId,
                                             @AuthenticationPrincipal AppUserPrincipal principal) {
        return scheduleService.manageableSchedules(activityId, principal);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<ScheduleResponse> create(@PathVariable Long activityId,
                                                   @Valid @RequestBody ScheduleRequest request,
                                                   @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduleService.create(activityId, request, principal));
    }

    @PutMapping("/{scheduleId}")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ScheduleResponse update(@PathVariable Long activityId, @PathVariable Long scheduleId,
                                   @Valid @RequestBody ScheduleUpdateRequest request,
                                   @AuthenticationPrincipal AppUserPrincipal principal) {
        return scheduleService.update(activityId, scheduleId, request, principal);
    }
}
