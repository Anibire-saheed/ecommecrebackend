package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.SellerProfile;
import com.ethica.marketplace.entity.enums.ApprovalStatus;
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
    private StoreType storeType;
    private String locationAddress;
    private String city;
    private String state;
    private java.math.BigDecimal latitude;
    private java.math.BigDecimal longitude;
    private String businessRegNumber;
    private ApprovalStatus approvalStatus;
    private String rejectionReason;

    public static SellerProfileResponse fromEntity(SellerProfile p) {
        return SellerProfileResponse.builder()
                .id(p.getId())
                .businessName(p.getBusinessName())
                .storeType(p.getStoreType())
                .locationAddress(p.getLocationAddress())
                .city(p.getCity())
                .state(p.getState())
                .latitude(p.getLatitude())
                .longitude(p.getLongitude())
                .businessRegNumber(p.getBusinessRegNumber())
                .approvalStatus(p.getApprovalStatus())
                .rejectionReason(p.getRejectionReason())
                .build();
    }
}
