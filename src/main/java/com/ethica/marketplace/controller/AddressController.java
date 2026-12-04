package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.AddressRequest;
import com.ethica.marketplace.dto.response.AddressResponse;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.AddressService;
import com.ethica.marketplace.util.NigeriaLocations;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/addresses")
@RequiredArgsConstructor
@Tag(name = "Addresses", description = "Add/list/delete addresses. Requires login. No verification step — accepted immediately on input.")
@SecurityRequirement(name = "bearerAuth")
public class AddressController {

    private final AddressService addressService;

    @GetMapping("/regions")
    public ResponseEntity<ApiResponse<List<String>>> listNigeriaRegions() {
        return ResponseEntity.ok(ApiResponse.success("OK", NigeriaLocations.STATES));
    }

    @GetMapping("/cities")
    public ResponseEntity<ApiResponse<List<String>>> listCitiesByState(
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String region) {
        String selectedRegion = state != null ? state : region;
        return ResponseEntity.ok(ApiResponse.success("OK", NigeriaLocations.getCities(selectedRegion)));
    }

    @GetMapping("/regions/{state}/cities")
    public ResponseEntity<ApiResponse<List<String>>> listCitiesForRegion(@PathVariable String state) {
        return ResponseEntity.ok(ApiResponse.success("OK", NigeriaLocations.getCities(state)));
    }

    @GetMapping("/locations")
    public ResponseEntity<ApiResponse<Map<String, List<String>>>> listAllNigeriaLocations() {
        return ResponseEntity.ok(ApiResponse.success("OK", NigeriaLocations.STATE_CITIES));
    }

    @PostMapping("/add-address")
    public ResponseEntity<ApiResponse<AddressResponse>> addAddress(@Valid @RequestBody AddressRequest request) {
        AddressResponse address = addressService.addAddress(SecurityUtil.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Address added", address));
    }

    @RequestMapping(value = "/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<ApiResponse<AddressResponse>> updateAddress(
            @PathVariable Long id, @Valid @RequestBody AddressRequest request) {
        AddressResponse address = addressService.updateAddress(SecurityUtil.currentUserId(), id, request);
        return ResponseEntity.ok(ApiResponse.success("Address updated", address));
    }

    @GetMapping("/my-addresses")
    public ResponseEntity<ApiResponse<List<AddressResponse>>> listMyDeliveryAddresses() {
        List<AddressResponse> addresses = addressService.getMyAddresses(SecurityUtil.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("OK", addresses));
    }

    @PatchMapping("/{id}/set-as-default")
    public ResponseEntity<ApiResponse<AddressResponse>> setDefaultDeliveryAddress(@PathVariable Long id) {
        AddressResponse address = addressService.setDefault(SecurityUtil.currentUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Default address updated", address));
    }

    @DeleteMapping("/{id}/delete-address")
    public ResponseEntity<ApiResponse<Void>> deleteDeliveryAddress(@PathVariable Long id) {
        addressService.deleteAddress(SecurityUtil.currentUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Address deleted"));
    }
}
