package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.CreateStaffRequest;
import com.ethica.marketplace.dto.request.GrantPermissionRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.StaffResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.enums.PermissionScope;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// All admin-only — protected by the existing "/api/admin/**" -> hasRole(ADMIN)
// rule in SecurityConfig. Full paths used throughout (no class-level
// @RequestMapping) so /api/admin/staff/** and /api/admin/admins can coexist
// cleanly under the same controller.
@RestController
@RequiredArgsConstructor
@Tag(name = "Staff Management (Admin)", description = "Admin creates staff/admin accounts and grants monitor permissions.")
@SecurityRequirement(name = "bearerAuth")
public class StaffController {

    private final StaffService staffService;

    // Staff accounts are created via invite link now — see
    // StaffInviteController (POST /api/admin/staff/invites).

    @GetMapping("/api/admin/staff")
    public ResponseEntity<ApiResponse<List<StaffResponse>>> listStaff() {
        return ResponseEntity.ok(ApiResponse.success("OK", staffService.listStaff()));
    }

    @PostMapping("/api/admin/staff/{id}/permissions")
    public ResponseEntity<ApiResponse<StaffResponse>> grantStaffPermission(
            @PathVariable Long id, @Valid @RequestBody GrantPermissionRequest request) {
        StaffResponse staff = staffService.grantPermission(SecurityUtil.currentUserId(), id, request.getScope());
        return ResponseEntity.ok(ApiResponse.success("Permission granted", staff));
    }

    @DeleteMapping("/api/admin/staff/{id}/permissions/{scope}")
    public ResponseEntity<ApiResponse<StaffResponse>> revokeStaffPermission(
            @PathVariable Long id, @PathVariable PermissionScope scope) {
        StaffResponse staff = staffService.revokePermission(id, scope);
        return ResponseEntity.ok(ApiResponse.success("Permission revoked", staff));
    }

    // onboard another full ADMIN — distinct from the one-time startup
    // bootstrap (AdminBootstrapRunner), this is how an existing admin brings
    // in more admins afterwards
    @PostMapping("/api/admin/admins")
    public ResponseEntity<ApiResponse<UserResponse>> createAdmin(@Valid @RequestBody CreateStaffRequest request) {
        UserResponse admin = staffService.createAdmin(SecurityUtil.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Admin account created — a password-setup code has been emailed to them", admin));
    }
}
