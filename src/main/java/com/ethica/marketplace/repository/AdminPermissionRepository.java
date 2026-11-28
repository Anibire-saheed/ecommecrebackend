package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.AdminPermission;
import com.ethica.marketplace.entity.enums.PermissionScope;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AdminPermissionRepository extends JpaRepository<AdminPermission, Long> {
    List<AdminPermission> findByUserId(Long userId);
    Optional<AdminPermission> findByUserIdAndScope(Long userId, PermissionScope scope);
    boolean existsByUserIdAndScope(Long userId, PermissionScope scope);
}
