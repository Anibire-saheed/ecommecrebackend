package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.AddressRequest;
import com.ethica.marketplace.dto.response.AddressResponse;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/addresses")
@RequiredArgsConstructor
@Tag(name = "Addresses", description = "Add/list/delete addresses. Requires login. No verification step — accepted immediately on input.")
@SecurityRequirement(name = "bearerAuth")
public class AddressController {

    private static final List<String> NIGERIA_STATES = List.of(
            "Abia", "Adamawa", "Akwa Ibom", "Anambra", "Bauchi", "Bayelsa",
            "Benue", "Borno", "Cross River", "Delta", "Ebonyi", "Edo",
            "Ekiti", "Enugu", "FCT (Abuja)", "Gombe", "Imo", "Jigawa",
            "Kaduna", "Kano", "Katsina", "Kebbi", "Kogi", "Kwara",
            "Lagos", "Nasarawa", "Niger", "Ogun", "Ondo", "Osun",
            "Oyo", "Plateau", "Rivers", "Sokoto", "Taraba", "Yobe", "Zamfara"
    );

    private final AddressService addressService;

    @GetMapping("/regions")
    public ResponseEntity<ApiResponse<List<String>>> listNigeriaRegions() {
        return ResponseEntity.ok(ApiResponse.success("OK", NIGERIA_STATES));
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
