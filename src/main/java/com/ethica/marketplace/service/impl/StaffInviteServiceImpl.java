package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.AcceptStaffInviteRequest;
import com.ethica.marketplace.dto.request.CreateStaffInviteRequest;
import com.ethica.marketplace.dto.response.AuthResponse;
import com.ethica.marketplace.dto.response.StaffInvitePreviewResponse;
import com.ethica.marketplace.dto.response.StaffInviteResponse;
import com.ethica.marketplace.entity.AdminPermission;
import com.ethica.marketplace.entity.StaffInvite;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.InviteStatus;
import com.ethica.marketplace.entity.enums.Role;
import com.ethica.marketplace.entity.enums.UserStatus;
import com.ethica.marketplace.exception.DuplicateResourceException;
import com.ethica.marketplace.exception.InvalidOtpException;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.repository.AdminPermissionRepository;
import com.ethica.marketplace.repository.StaffInviteRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.MailService;
import com.ethica.marketplace.service.StaffInviteService;
import com.ethica.marketplace.service.TokenIssuanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StaffInviteServiceImpl implements StaffInviteService {

    private final StaffInviteRepository inviteRepository;
    private final UserRepository userRepository;
    private final AdminPermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final TokenIssuanceService tokenIssuanceService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Override
    @Transactional
    public StaffInviteResponse createInvite(Long adminId, CreateStaffInviteRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        if (inviteRepository.existsByEmailAndStatus(request.getEmail(), InviteStatus.PENDING)) {
            throw new DuplicateResourceException("A pending invite already exists for this email");
        }

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));

        StaffInvite invite = StaffInvite.builder()
                .email(request.getEmail())
                .token(UUID.randomUUID().toString())
                .status(InviteStatus.PENDING)
                .permissions(request.getPermissions())
                .invitedBy(admin)
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();
        invite = inviteRepository.save(invite);

        String link = buildInviteLink(invite.getToken());
        String scopeList = invite.getPermissions().stream()
                .map(Enum::name)
                .reduce((a, b) -> a + ", " + b)
                .orElse("");

        mailService.sendPlainEmail(invite.getEmail(), "You've been invited to join as staff",
                "You've been invited to join as a staff member, with access to: " + scopeList
                        + ".\n\nComplete your account setup here: " + link
                        + "\n\nThis link expires in 7 days.");

        return StaffInviteResponse.fromEntity(invite, link);
    }

    @Override
    public List<StaffInviteResponse> listInvites() {
        return inviteRepository.findAll().stream()
                .map(invite -> StaffInviteResponse.fromEntity(invite, buildInviteLink(invite.getToken())))
                .toList();
    }

    @Override
    @Transactional
    public void revokeInvite(Long inviteId) {
        StaffInvite invite = inviteRepository.findById(inviteId)
                .orElseThrow(() -> new ResourceNotFoundException("Invite not found"));
        if (invite.getStatus() != InviteStatus.PENDING) {
            throw new IllegalStateException("Only a pending invite can be revoked — this one is " + invite.getStatus());
        }
        invite.setStatus(InviteStatus.REVOKED);
        inviteRepository.save(invite);
    }

    @Override
    @Transactional
    public StaffInvitePreviewResponse previewInvite(String token) {
        StaffInvite invite = getValidPendingInvite(token);
        return StaffInvitePreviewResponse.builder()
                .email(invite.getEmail())
                .permissions(invite.getPermissions())
                .expiresAt(invite.getExpiresAt())
                .build();
    }

    @Override
    @Transactional
    public AuthResponse acceptInvite(String token, AcceptStaffInviteRequest request) {
        StaffInvite invite = getValidPendingInvite(token);

        // Re-check email here, not just at invite-creation time — someone
        // could have self-signed-up with this exact email via /api/auth/signup
        // in the window between the invite being created and being accepted.
        // Without this, the save() below would hit the DB's unique constraint
        // directly and surface as an opaque 500 instead of a clean error.
        if (userRepository.existsByEmail(invite.getEmail())) {
            throw new DuplicateResourceException(
                    "An account with this email was created after this invite was sent — ask an admin to issue a new invite");
        }
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("An account with this phone number already exists");
        }

        // the link itself was the proof of ownership (it was emailed to
        // invite.getEmail() and nowhere else) — so the account is active and
        // email-verified immediately, no separate OTP step needed
        User staff = User.builder()
                .email(invite.getEmail())
                .phone(request.getPhone())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(Role.STAFF)
                .status(UserStatus.ACTIVE)
                .emailVerified(true)
                .build();
        staff = userRepository.save(staff);

        for (var scope : invite.getPermissions()) {
            AdminPermission permission = AdminPermission.builder()
                    .user(staff)
                    .scope(scope)
                    .grantedBy(invite.getInvitedBy())
                    .build();
            permissionRepository.save(permission);
        }

        invite.setStatus(InviteStatus.ACCEPTED);
        invite.setCreatedUser(staff);
        invite.setAcceptedAt(LocalDateTime.now());
        inviteRepository.save(invite);

        return tokenIssuanceService.issueNewSession(staff);
    }

    // ---------- helpers ----------

    private StaffInvite getValidPendingInvite(String token) {
        StaffInvite invite = inviteRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invite not found"));

        if (invite.getStatus() == InviteStatus.PENDING && invite.getExpiresAt().isBefore(LocalDateTime.now())) {
            invite.setStatus(InviteStatus.EXPIRED);
            inviteRepository.save(invite);
        }
        if (invite.getStatus() != InviteStatus.PENDING) {
            throw new InvalidOtpException("This invite is no longer valid (" + invite.getStatus() + ")");
        }
        return invite;
    }

    private String buildInviteLink(String token) {
        return frontendUrl + "/staff-onboard?token=" + token;
    }
}
