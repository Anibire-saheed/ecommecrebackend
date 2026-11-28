package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.AcceptStaffInviteRequest;
import com.ethica.marketplace.dto.request.CreateStaffInviteRequest;
import com.ethica.marketplace.dto.response.AuthResponse;
import com.ethica.marketplace.dto.response.StaffInvitePreviewResponse;
import com.ethica.marketplace.dto.response.StaffInviteResponse;

import java.util.List;

public interface StaffInviteService {
    // Admin specifies the email and which areas the staff member will be
    // able to monitor — the account itself doesn't exist until accepted.
    StaffInviteResponse createInvite(Long adminId, CreateStaffInviteRequest request);

    List<StaffInviteResponse> listInvites();

    // PENDING only — ACCEPTED/EXPIRED invites can't be revoked (nothing to stop)
    void revokeInvite(Long inviteId);

    // Public — no account exists yet, so no auth. Lets the frontend show
    // "You've been invited with access to: Orders, Products" before asking
    // for a password.
    StaffInvitePreviewResponse previewInvite(String token);

    // Public — creates the STAFF account, applies every permission on the
    // invite, and logs them straight in (returns tokens) so the frontend can
    // go directly to a dashboard afterward.
    AuthResponse acceptInvite(String token, AcceptStaffInviteRequest request);
}
