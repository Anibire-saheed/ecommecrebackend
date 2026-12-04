package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.SellerProfile;
import com.ethica.marketplace.entity.enums.ApprovalStatus;
import com.ethica.marketplace.entity.enums.RegistrationType;
import com.ethica.marketplace.entity.enums.StoreType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SellerProfileResponse {
    private Long id;
    private String businessName;
    private String businessEmail;
    private String businessPhone;
    private StoreType storeType;
    private String locationAddress;
    private String city;
    private String state;
    private java.math.BigDecimal latitude;
    private java.math.BigDecimal longitude;
    private RegistrationType registrationType;
    private String businessRegNumber;
    private String docUrl;
    private ApprovalStatus approvalStatus;
    private String rejectionReason;

    public static SellerProfileResponse fromEntity(SellerProfile p) {
        return SellerProfileResponse.builder()
                .id(p.getId())
                .businessName(p.getBusinessName())
                .businessEmail(p.getBusinessEmail())
                .businessPhone(p.getBusinessPhone())
                .storeType(p.getStoreType())
                .locationAddress(p.getLocationAddress())
                .city(p.getCity())
                .state(p.getState())
                .latitude(p.getLatitude())
                .longitude(p.getLongitude())
                .registrationType(p.getRegistrationType())
                .businessRegNumber(p.getBusinessRegNumber())
                .docUrl(p.getDocUrl())
                .approvalStatus(p.getApprovalStatus())
                .rejectionReason(p.getRejectionReason())
                .build();
    }
}
