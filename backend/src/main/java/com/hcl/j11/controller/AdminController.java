package com.hcl.j11.controller;

import com.hcl.j11.dto.activity.ActivityResponse;
import com.hcl.j11.dto.activity.ModerationItemResponse;
import com.hcl.j11.dto.admin.OperatorAdminResponse;
import com.hcl.j11.dto.admin.PlatformMetricsResponse;
import com.hcl.j11.dto.admin.RejectRequest;
import com.hcl.j11.dto.admin.VerifyOperatorRequest;
import com.hcl.j11.service.ActivityService;
import com.hcl.j11.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin console.
 * <ul>
 *   <li>GET   /api/v1/admin/metrics</li>
 *   <li>GET   /api/v1/admin/operators?verified=</li>
 *   <li>PATCH /api/v1/admin/operators/{id}/verify      { verified }</li>
 *   <li>GET   /api/v1/admin/activities?status=ALL|PENDING|APPROVED|REJECTED</li>
 *   <li>PATCH /api/v1/admin/activities/{id}/approve</li>
 *   <li>PATCH /api/v1/admin/activities/{id}/reject      { reason }</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final ActivityService activityService;

    public AdminController(AdminService adminService, ActivityService activityService) {
        this.adminService = adminService;
        this.activityService = activityService;
    }

    @GetMapping("/metrics")
    public PlatformMetricsResponse metrics() {
        return adminService.metrics();
    }

    @GetMapping("/operators")
    public List<OperatorAdminResponse> operators(@RequestParam(required = false) Boolean verified) {
        return adminService.operators(verified);
    }

    @PatchMapping("/operators/{id}/verify")
    public OperatorAdminResponse verify(@PathVariable Long id, @Valid @RequestBody VerifyOperatorRequest request) {
        return adminService.setVerified(id, request.verified());
    }

    @GetMapping("/activities")
    public List<ModerationItemResponse> moderationQueue(@RequestParam(required = false, defaultValue = "ALL") String status) {
        return activityService.moderationQueue(status);
    }

    @PatchMapping("/activities/{id}/approve")
    public ActivityResponse approve(@PathVariable Long id) {
        return activityService.approve(id);
    }

    @PatchMapping("/activities/{id}/reject")
    public ActivityResponse reject(@PathVariable Long id, @Valid @RequestBody RejectRequest request) {
        return activityService.reject(id, request.reason());
    }
}
