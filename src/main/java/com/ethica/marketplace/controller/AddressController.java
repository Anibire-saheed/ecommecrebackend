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

    private final AddressService addressService;

    @PostMapping("/add-address")
    public ResponseEntity<ApiResponse<AddressResponse>> addAddress(@Valid @RequestBody AddressRequest request) {
        AddressResponse address = addressService.addAddress(SecurityUtil.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Address added", address));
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
