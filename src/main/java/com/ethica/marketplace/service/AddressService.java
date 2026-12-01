package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.AddressRequest;
import com.ethica.marketplace.dto.response.AddressResponse;

import java.util.List;

public interface AddressService {
    // No OTP/verification step — buyers and sellers just input an address
    // and it's accepted. If latitude/longitude are supplied (e.g. from a
    // map picker on the frontend), it's recorded as location-backed
    // (GEOCODE); otherwise it's accepted as typed (MANUAL). Either way
    // there's nothing blocking the address from being used immediately.
    AddressResponse addAddress(Long userId, AddressRequest request);
    AddressResponse updateAddress(Long userId, Long addressId, AddressRequest request);
    List<AddressResponse> getMyAddresses(Long userId);
    AddressResponse setDefault(Long userId, Long addressId);
    void deleteAddress(Long userId, Long addressId);
}
