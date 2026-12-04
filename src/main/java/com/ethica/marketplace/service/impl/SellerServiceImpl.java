package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.SellerApplicationRequest;
import com.ethica.marketplace.dto.request.SellerDecisionRequest;
import com.ethica.marketplace.dto.request.StoreLocationRequest;
import com.ethica.marketplace.dto.response.SellerProfileResponse;
import com.ethica.marketplace.entity.SellerProfile;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.ApprovalStatus;
import com.ethica.marketplace.entity.enums.RegistrationType;
import com.ethica.marketplace.entity.enums.Role;
import com.ethica.marketplace.entity.enums.StoreType;
import com.ethica.marketplace.exception.DuplicateResourceException;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.repository.SellerProfileRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.MailService;
import com.ethica.marketplace.service.SellerService;
import com.ethica.marketplace.util.HtmlSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.net.URI;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SellerServiceImpl implements SellerService {

    private final SellerProfileRepository sellerProfileRepository;
    private final UserRepository userRepository;
    private final MailService mailService;
    private final HtmlSanitizer htmlSanitizer;

    @Override
    @Transactional
    public SellerProfileResponse apply(Long userId, SellerApplicationRequest request) {
        StoreType storeType = request.getStoreType() == null ? StoreType.OTHER : request.getStoreType();
        boolean hasCoordinates = request.getLatitude() != null && request.getLongitude() != null;
        boolean hasPartialCoordinates = (request.getLatitude() == null) != (request.getLongitude() == null);
        if (hasPartialCoordinates) {
            throw new IllegalStateException("Store latitude and longitude must be provided together");
        }
        if ((storeType == StoreType.PHYSICAL || storeType == StoreType.BOTH) && !hasCoordinates) {
            throw new IllegalStateException("Latitude and longitude are required for physical locations");
        }
        if (sellerProfileRepository.findByUserId(userId).isPresent()) {
            throw new DuplicateResourceException("A seller application already exists for this account");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        RegistrationType regType = request.getRegistrationType() == null
                ? RegistrationType.UNREGISTERED
                : request.getRegistrationType();
        String regNumber = request.getBusinessRegNumber() == null
                ? null
                : request.getBusinessRegNumber().trim();
        String docUrl = request.getDocUrl() == null || request.getDocUrl().isBlank()
                ? null
                : request.getDocUrl().trim();
        if (regType != RegistrationType.UNREGISTERED) {
            if (regNumber == null || !regNumber.matches("^[A-Za-z0-9\\-]{5,30}$")) {
                throw new IllegalStateException(
                        "A valid business registration number (5-30 alphanumeric characters) is required for " + regType);
            }
            if (!isValidDocumentUrl(docUrl)) {
                throw new IllegalStateException("A valid document URL (proof of business) is required for registered businesses");
            }
        }

        SellerProfile profile = SellerProfile.builder()
                .user(user)
                // sanitized because this is shown publicly to buyers as
                // "sold by X" (see ProductResponse.sellerBusinessName) —
                // businessRegNumber below is admin-facing only, left as-is
                .businessName(htmlSanitizer.stripTags(request.getBusinessName()))
                .businessEmail(request.getBusinessEmail())
                .businessPhone(request.getBusinessPhone())
                .nin(request.getNin())
                .storeType(storeType)
                .locationAddress(request.getLocationAddress())
                .city(request.getCity())
                .state(request.getState())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .registrationType(regType)
                .businessRegNumber(regNumber)
                .docUrl(docUrl)
                .approvalStatus(ApprovalStatus.PENDING)
                .build();
        profile = sellerProfileRepository.save(profile);

        return SellerProfileResponse.fromEntity(profile);
    }

    private boolean isValidDocumentUrl(String value) {
        if (value == null) return false;
        try {
            URI uri = URI.create(value);
            return uri.isAbsolute() && uri.getHost() != null
                    && ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    @Override
    public SellerProfileResponse getMyProfile(Long userId) {
        SellerProfile profile = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No seller application found"));
        return SellerProfileResponse.fromEntity(profile);
    }

    @Override
    @Transactional
    public SellerProfileResponse updateStoreLocation(Long userId, StoreLocationRequest request) {
        SellerProfile profile = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No seller application found"));
        if (request.getLocationAddress() != null) profile.setLocationAddress(request.getLocationAddress());
        if (request.getCity() != null) profile.setCity(request.getCity());
        if (request.getState() != null) profile.setState(request.getState());

        var latitude = request.getLatitude() != null ? request.getLatitude() : profile.getLatitude();
        var longitude = request.getLongitude() != null ? request.getLongitude() : profile.getLongitude();
        boolean requiresCoordinates = profile.getStoreType() == com.ethica.marketplace.entity.enums.StoreType.PHYSICAL
                || profile.getStoreType() == com.ethica.marketplace.entity.enums.StoreType.BOTH;
        if (requiresCoordinates && (latitude == null || longitude == null)) {
            throw new IllegalArgumentException("Physical stores must provide latitude and longitude");
        }
        profile.setLatitude(latitude);
        profile.setLongitude(longitude);
        return SellerProfileResponse.fromEntity(sellerProfileRepository.save(profile));
    }

    @Override
    public List<SellerProfileResponse> getPending() {
        return sellerProfileRepository.findAll().stream()
                .filter(p -> p.getApprovalStatus() == ApprovalStatus.PENDING)
                .map(SellerProfileResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public SellerProfileResponse decide(Long sellerProfileId, SellerDecisionRequest request) {
        SellerProfile profile = sellerProfileRepository.findById(sellerProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller application not found"));

        if (Boolean.TRUE.equals(request.getApprove())) {
            profile.setApprovalStatus(ApprovalStatus.APPROVED);
            profile.setApprovedAt(LocalDateTime.now());
            User user = profile.getUser();
            if (user.getRole() == Role.BUYER) {
                user.setRole(Role.SELLER);
                userRepository.save(user);
            }
            mailService.sendTemplate(user.getEmail(), "Seller application approved",
                    "email/seller-application-status", Map.of(
                            "name", user.getFirstName() == null ? "there" : user.getFirstName(),
                            "businessName", profile.getBusinessName() == null ? "your business" : profile.getBusinessName(),
                            "status", "approved",
                            "rejectionReason", ""));
        } else {
            String reason = (request.getRejectionReason() == null || request.getRejectionReason().isBlank())
                    ? "No reason provided"
                    : request.getRejectionReason();
            profile.setApprovalStatus(ApprovalStatus.REJECTED);
            profile.setRejectionReason(reason);
            User user = profile.getUser();
            mailService.sendTemplate(user.getEmail(), "Seller application update",
                    "email/seller-application-status", Map.of(
                            "name", user.getFirstName() == null ? "there" : user.getFirstName(),
                            "businessName", profile.getBusinessName() == null ? "your business" : profile.getBusinessName(),
                            "status", "rejected",
                            "rejectionReason", reason));
        }

        profile = sellerProfileRepository.save(profile);
        return SellerProfileResponse.fromEntity(profile);
    }
}
