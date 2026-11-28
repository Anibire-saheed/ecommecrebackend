package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.CreateStaffRequest;
import com.ethica.marketplace.dto.response.StaffResponse;
import com.ethica.marketplace.dto.response.UserResponse;
import com.ethica.marketplace.entity.AdminPermission;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.OtpPurpose;
import com.ethica.marketplace.entity.enums.PermissionScope;
import com.ethica.marketplace.entity.enums.Role;
import com.ethica.marketplace.entity.enums.UserStatus;
import com.ethica.marketplace.exception.DuplicateResourceException;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.AdminPermissionRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.OtpService;
import com.ethica.marketplace.service.StaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StaffServiceImpl implements StaffService {

    private final UserRepository userRepository;
    private final AdminPermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;

    @Override
    @Transactional
    public UserResponse createAdmin(Long requestingAdminId, CreateStaffRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("An account with this phone number already exists");
        }
        // requestingAdminId isn't otherwise used yet, but kept as a parameter
        // in case you want to log/audit who onboarded which admin later
        userRepository.findById(requestingAdminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));

        User newAdmin = User.builder()
                .email(request.getEmail())
                .phone(request.getPhone())
                .passwordHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(Role.ADMIN)
                .status(UserStatus.PENDING_VERIFICATION)
                .build();
        newAdmin = userRepository.save(newAdmin);

        otpService.issueOtp(newAdmin, OtpPurpose.PASSWORD_RESET);

        return UserResponse.fromEntity(newAdmin);
    }

    @Override
    public List<StaffResponse> listStaff() {
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STAFF)
                .map(u -> StaffResponse.fromEntity(u, permissionsOf(u.getId())))
                .toList();
    }

    @Override
    @Transactional
    public StaffResponse grantPermission(Long adminId, Long staffUserId, PermissionScope scope) {
        User staff = userRepository.findById(staffUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff user not found"));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found"));

        if (permissionRepository.existsByUserIdAndScope(staffUserId, scope)) {
            return StaffResponse.fromEntity(staff, permissionsOf(staffUserId));
        }

        AdminPermission permission = AdminPermission.builder()
                .user(staff)
                .scope(scope)
                .grantedBy(admin)
                .build();
        permissionRepository.save(permission);

        return StaffResponse.fromEntity(staff, permissionsOf(staffUserId));
    }

    @Override
    @Transactional
    public StaffResponse revokePermission(Long staffUserId, PermissionScope scope) {
        User staff = userRepository.findById(staffUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff user not found"));

        permissionRepository.findByUserIdAndScope(staffUserId, scope)
                .ifPresent(permissionRepository::delete);

        return StaffResponse.fromEntity(staff, permissionsOf(staffUserId));
    }

    @Override
    public List<PermissionScope> getMyPermissions(Long userId) {
        return permissionsOf(userId);
    }

    @Override
    public void requirePermission(Long userId, PermissionScope scope) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getRole() == Role.ADMIN) {
            return; // ADMIN always has full access
        }
        if (!permissionRepository.existsByUserIdAndScope(userId, scope)) {
            throw new UnauthorizedException("You don't have monitor access to " + scope.name().toLowerCase());
        }
    }

    private List<PermissionScope> permissionsOf(Long userId) {
        return permissionRepository.findByUserId(userId).stream()
                .map(AdminPermission::getScope)
                .toList();
    }
}
