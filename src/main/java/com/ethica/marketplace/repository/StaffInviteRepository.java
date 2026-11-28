package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.StaffInvite;
import com.ethica.marketplace.entity.enums.InviteStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StaffInviteRepository extends JpaRepository<StaffInvite, Long> {
    Optional<StaffInvite> findByToken(String token);
    boolean existsByEmailAndStatus(String email, InviteStatus status);
}
