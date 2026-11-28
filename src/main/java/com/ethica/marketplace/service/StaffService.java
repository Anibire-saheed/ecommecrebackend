package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.CreateStaffRequest;
import com.ethica.marketplace.dto.response.StaffResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.enums.PermissionScope;

import java.util.List;

public interface StaffService {
    // Staff accounts are no longer created directly here — see
    // StaffInviteService: admin sends an invite link with permissions
    // attached, staff completes their own signup via that link.

    // lets an existing ADMIN onboard another full ADMIN account — the only
    // way to create one besides the one-time startup bootstrap (see
    // AdminBootstrapRunner). Same unusable-password + OTP pattern as staff.
    UserResponse createAdmin(Long requestingAdminId, CreateStaffRequest request);
    List<StaffResponse> listStaff();
    StaffResponse grantPermission(Long adminId, Long staffUserId, PermissionScope scope);
    StaffResponse revokePermission(Long staffUserId, PermissionScope scope);
    List<PermissionScope> getMyPermissions(Long userId);

    // Throws UnauthorizedException if the user (STAFF or otherwise) does not
    // hold the given scope. ADMIN always passes, since ADMIN already has
    // unrestricted access via its own role-gated endpoints.
    void requirePermission(Long userId, PermissionScope scope);
}
