package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.AddressRequest;
import com.ethica.marketplace.dto.response.AddressResponse;
import com.ethica.marketplace.entity.Address;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.VerifyMethod;
import com.ethica.marketplace.entity.enums.VerifyStatus;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.AddressRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public AddressResponse addAddress(Long userId, AddressRequest request) {
        if ((request.getLatitude() == null) != (request.getLongitude() == null)) {
            throw new IllegalStateException("Address latitude and longitude must be provided together");
        }
        User user = getUser(userId);

        boolean hasLocation = request.getLatitude() != null && request.getLongitude() != null;

        Address address = Address.builder()
                .user(user)
                .line1(request.getLine1())
                .line2(request.getLine2())
                .city(request.getCity())
                .state(request.getState())
                .postalCode(request.getPostalCode())
                .country(request.getCountry())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                // No code, no waiting — accepted immediately. If coordinates
                // came with it (e.g. a map picker on the frontend), it's
                // recorded as location-backed; otherwise just as typed.
                .verifyStatus(VerifyStatus.VERIFIED)
                .verifyMethod(hasLocation ? VerifyMethod.GEOCODE : VerifyMethod.MANUAL)
                .verifiedAt(LocalDateTime.now())
                .defaultAddress(request.isDefaultAddress())
                .build();
        address = addressRepository.save(address);

        return AddressResponse.fromEntity(address);
    }

    @Override
    @Transactional
    public AddressResponse updateAddress(Long userId, Long addressId, AddressRequest request) {
        if ((request.getLatitude() == null) != (request.getLongitude() == null)) {
            throw new IllegalStateException("Address latitude and longitude must be provided together");
        }
        Address address = getOwnedAddress(userId, addressId);
        boolean hasLocation = request.getLatitude() != null && request.getLongitude() != null;

        address.setLine1(request.getLine1());
        address.setLine2(request.getLine2());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPostalCode(request.getPostalCode());
        address.setCountry(request.getCountry());
        address.setLatitude(request.getLatitude());
        address.setLongitude(request.getLongitude());
        address.setVerifyStatus(VerifyStatus.VERIFIED);
        address.setVerifyMethod(hasLocation ? VerifyMethod.GEOCODE : VerifyMethod.MANUAL);
        address.setVerifiedAt(LocalDateTime.now());

        if (request.isDefaultAddress()) {
            List<Address> all = addressRepository.findByUserId(userId);
            all.forEach(a -> a.setDefaultAddress(a.getId().equals(addressId)));
            addressRepository.saveAll(all);
        } else {
            address.setDefaultAddress(false);
        }

        return AddressResponse.fromEntity(addressRepository.save(address));
    }

    @Override
    public List<AddressResponse> getMyAddresses(Long userId) {
        return addressRepository.findByUserId(userId).stream()
                .map(AddressResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public AddressResponse setDefault(Long userId, Long addressId) {
        List<Address> all = addressRepository.findByUserId(userId);
        Address target = all.stream()
                .filter(a -> a.getId().equals(addressId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));

        all.forEach(a -> a.setDefaultAddress(a.getId().equals(addressId)));
        addressRepository.saveAll(all);

        return AddressResponse.fromEntity(target);
    }

    @Override
    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Address address = getOwnedAddress(userId, addressId);
        addressRepository.delete(address);
    }

    // ---------- helpers ----------

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Address getOwnedAddress(Long userId, Long addressId) {
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        if (!address.getUser().getId().equals(userId)) {
            throw new UnauthorizedException("This address does not belong to you");
        }
        return address;
    }
}
