package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.entity.OtpVerification;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.OtpPurpose;
import com.ethica.marketplace.exception.InvalidOtpException;
import com.ethica.marketplace.repository.OtpVerificationRepository;
import com.ethica.marketplace.service.MailService;
import com.ethica.marketplace.service.OtpService;
import com.ethica.marketplace.util.HashUtil;
import com.ethica.marketplace.util.OtpGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    private final OtpVerificationRepository otpRepository;
    private final MailService mailService;
    private final OtpGenerator otpGenerator;
    private final HashUtil hashUtil;

    @Value("${app.otp.expiry-minutes:10}")
    private int otpExpiryMinutes;

    @Override
    @Transactional
    public void issueOtp(User user, OtpPurpose purpose) {
        issueOtpToEmail(user, user.getEmail(), purpose);
    }

    @Override
    @Transactional
    public void issueOtpToEmail(User user, String targetEmail, OtpPurpose purpose) {
        String code = otpGenerator.generate();

        OtpVerification otp = OtpVerification.builder()
                .user(user)
                .purpose(purpose)
                .codeHash(hashUtil.sha256(code))
                .expiresAt(LocalDateTime.now().plusMinutes(otpExpiryMinutes))
                .used(false)
                .attempts(0)
                .build();
        otpRepository.save(otp);

        String label = purpose.name().toLowerCase().replace('_', ' ');
        mailService.sendOtpEmail(targetEmail, code, label);
    }

    @Override
    @Transactional
    public OtpVerification validateAndConsume(User user, String rawCode, OtpPurpose purpose) {
        OtpVerification otp = otpRepository
                .findTopByUserIdAndPurposeAndUsedFalseOrderByCreatedAtDesc(user.getId(), purpose)
                .orElseThrow(() -> new InvalidOtpException("No active code found — request a new one"));

        if (otp.isUsed() || otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidOtpException("This code has expired — request a new one");
        }
        if (otp.getAttempts() >= 5) {
            throw new InvalidOtpException("Too many attempts — request a new code");
        }
        if (!hashUtil.matches(rawCode, otp.getCodeHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRepository.save(otp);
            throw new InvalidOtpException("Incorrect code");
        }

        otp.setUsed(true);
        return otpRepository.save(otp);
    }

    @Override
    @Transactional
    public OtpVerification validateAndConsume(String rawCode, OtpPurpose purpose) {
        String codeHash = hashUtil.sha256(rawCode);
        List<OtpVerification> matches = otpRepository.findAllByPurposeAndCodeHashAndUsedFalse(purpose, codeHash);
        if (matches.size() != 1) {
            throw new InvalidOtpException("Invalid or expired code — request a new one");
        }

        OtpVerification otp = matches.get(0);
        OtpVerification latest = otpRepository
                .findTopByUserIdAndPurposeAndUsedFalseOrderByCreatedAtDesc(otp.getUser().getId(), purpose)
                .orElseThrow(() -> new InvalidOtpException("Invalid or expired code — request a new one"));
        if (!latest.getId().equals(otp.getId())) {
            throw new InvalidOtpException("Invalid or expired code — request a new one");
        }
        if (otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidOtpException("This code has expired — request a new one");
        }
        if (otp.getAttempts() >= 5) {
            throw new InvalidOtpException("Too many attempts — request a new code");
        }

        otp.setUsed(true);
        return otpRepository.save(otp);
    }
}
