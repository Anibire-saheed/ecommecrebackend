package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.SellerProfile;
import com.ethica.marketplace.entity.enums.StoreType;
import com.ethica.marketplace.repository.NearbyStoreProjection;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;

@Value
@Builder
public class StoreResponse {
    Long id;
    String name;
    StoreType type;
    String locationAddress;
    String city;
    String state;
    BigDecimal latitude;
    BigDecimal longitude;
    Double distanceKm;

    public static StoreResponse fromEntity(SellerProfile seller) {
        return StoreResponse.builder()
                .id(seller.getId())
                .name(seller.getBusinessName())
                .type(seller.getStoreType())
                .locationAddress(seller.getLocationAddress())
                .city(seller.getCity())
                .state(seller.getState())
                .latitude(seller.getLatitude())
                .longitude(seller.getLongitude())
                .build();
    }

    public static StoreResponse fromNearbyProjection(NearbyStoreProjection projection) {
        return StoreResponse.builder()
                .id(projection.getId())
                .name(projection.getName())
                .type(StoreType.valueOf(projection.getStoreType()))
                .locationAddress(projection.getLocationAddress())
                .city(projection.getCity())
                .state(projection.getState())
                .latitude(projection.getLatitude())
                .longitude(projection.getLongitude())
                .distanceKm(projection.getDistanceKm())
                .build();
    }
}


