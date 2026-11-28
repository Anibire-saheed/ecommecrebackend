package com.ethica.marketplace.repository;

import java.math.BigDecimal;

public interface NearbyStoreProjection {
    Long getId();
    String getName();
    String getStoreType();
    String getLocationAddress();
    String getCity();
    String getState();
    BigDecimal getLatitude();
    BigDecimal getLongitude();
    Double getDistanceKm();
}
