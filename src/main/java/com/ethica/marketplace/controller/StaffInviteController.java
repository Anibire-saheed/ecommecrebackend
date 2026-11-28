package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.AcceptStaffInviteRequest;
import com.ethica.marketplace.dto.request.CreateStaffInviteRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.AuthResponse;
import com.ethica.marketplace.dto.response.StaffInvitePreviewResponse;
import com.ethica.marketplace.dto.response.StaffInviteResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.StaffInviteService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Admin management endpoints here are under /api/admin/staff/invites —
// protected by the existing "/api/admin/**" -> hasRole(ADMIN) rule in
// SecurityConfig. The two accept-flow endpoints are under /api/staff-invites
// and are public (see SecurityConfig PUBLIC_ENDPOINTS) — no account exists
// yet for the invitee, so there's nothing to authenticate with.
@RestController
@RequiredArgsConstructor
@Tag(name = "Staff Invites", description = "Admin sends an invite link with permissions attached; staff completes their own signup via the link.")
public class StaffInviteController {

    private final StaffInviteService inviteService;

    @PostMapping("/api/admin/staff/invites")
    public ResponseEntity<ApiResponse<StaffInviteResponse>> createStaffInvite(@Valid @RequestBody CreateStaffInviteRequest request) {
        StaffInviteResponse invite = inviteService.createInvite(SecurityUtil.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Invite created and emailed", invite));
    }

    @GetMapping("/api/admin/staff/invites")
    public ResponseEntity<ApiResponse<List<StaffInviteResponse>>> listStaffInvites() {
        return ResponseEntity.ok(ApiResponse.success("OK", inviteService.listInvites()));
    }

    @DeleteMapping("/api/admin/staff/invites/{id}")
    public ResponseEntity<ApiResponse<Void>> revokeStaffInvite(@PathVariable Long id) {
        inviteService.revokeInvite(id);
        return ResponseEntity.ok(ApiResponse.success("Invite revoked"));
    }

    // ---- public — no account exists yet for the invitee ----

    @GetMapping("/api/staff-invites/{token}")
    public ResponseEntity<ApiResponse<StaffInvitePreviewResponse>> previewStaffInvite(@PathVariable String token) {
        return ResponseEntity.ok(ApiResponse.success("OK", inviteService.previewInvite(token)));
    }

    @PostMapping("/api/staff-invites/{token}/accept")
    public ResponseEntity<ApiResponse<AuthResponse>> acceptStaffInvite(
            @PathVariable String token, @Valid @RequestBody AcceptStaffInviteRequest request) {
        AuthResponse response = inviteService.acceptInvite(token, request);
        return ResponseEntity.ok(ApiResponse.success("Welcome aboard — you're now logged in", response));
    }
}
