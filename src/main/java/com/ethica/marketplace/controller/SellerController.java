package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.SellerApplicationRequest;
import com.ethica.marketplace.dto.request.SellerDecisionRequest;
import com.ethica.marketplace.dto.request.StoreLocationRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.SellerProfileResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.SellerService;
import com.ethica.marketplace.service.SellerDocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Seller Onboarding", description = "Seller applies for approval; admin approves/rejects. Requires login.")
@SecurityRequirement(name = "bearerAuth")
public class SellerController {

    private final SellerService sellerService;
    private final SellerDocumentService sellerDocumentService;

    @PostMapping(value = "/api/seller/application-document", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadApplicationDocument(
            @RequestPart("document") MultipartFile document) {
        String url = sellerDocumentService.upload(document);
        return ResponseEntity.ok(ApiResponse.success("Document uploaded", Map.of("url", url)));
    }

    @PostMapping("/api/seller/apply")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> submitSellerApplication(
            @Valid @RequestBody SellerApplicationRequest request) {
        SellerProfileResponse profile = sellerService.apply(SecurityUtil.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Application submitted — pending admin review", profile));
    }

    @GetMapping("/api/seller/me")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> myProfile() {
        SellerProfileResponse profile = sellerService.getMyProfile(SecurityUtil.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("OK", profile));
    }

    @PatchMapping("/api/seller/store-location")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> updateStoreLocation(
            @Valid @RequestBody StoreLocationRequest request) {
        SellerProfileResponse profile = sellerService.updateStoreLocation(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Store location updated", profile));
    }

    @GetMapping("/api/admin/sellers/pending")
    public ResponseEntity<ApiResponse<List<SellerProfileResponse>>> listPendingSellerApplications() {
        return ResponseEntity.ok(ApiResponse.success("OK", sellerService.getPending()));
    }

    @PostMapping("/api/admin/sellers/{id}/decision")
    public ResponseEntity<ApiResponse<SellerProfileResponse>> reviewSellerApplication(
            @PathVariable Long id, @Valid @RequestBody SellerDecisionRequest request) {
        SellerProfileResponse profile = sellerService.decide(id, request);
        return ResponseEntity.ok(ApiResponse.success("Decision recorded", profile));
    }
}
