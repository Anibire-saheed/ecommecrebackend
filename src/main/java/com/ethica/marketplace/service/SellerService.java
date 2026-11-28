package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.SellerApplicationRequest;
import com.ethica.marketplace.dto.request.SellerDecisionRequest;
import com.ethica.marketplace.dto.request.StoreLocationRequest;
import com.ethica.marketplace.dto.response.SellerProfileResponse;

import java.util.List;

public interface SellerService {
    SellerProfileResponse apply(Long userId, SellerApplicationRequest request);
    SellerProfileResponse getMyProfile(Long userId);
    SellerProfileResponse updateStoreLocation(Long userId, StoreLocationRequest request);
    List<SellerProfileResponse> getPending();
    SellerProfileResponse decide(Long sellerProfileId, SellerDecisionRequest request);
}
