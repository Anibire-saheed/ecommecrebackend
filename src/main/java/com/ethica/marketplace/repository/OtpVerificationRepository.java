package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.OtpVerification;
import com.ethica.marketplace.entity.enums.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {
    Optional<OtpVerification> findTopByUserIdAndPurposeAndUsedFalseOrderByCreatedAtDesc(
            Long userId, OtpPurpose purpose);

    List<OtpVerification> findAllByPurposeAndCodeHashAndUsedFalse(OtpPurpose purpose, String codeHash);
}
