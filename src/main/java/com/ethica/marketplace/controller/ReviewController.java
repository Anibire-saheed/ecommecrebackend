package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.ReviewRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.PageResponse;
import com.ethica.marketplace.dto.response.ReviewResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.function.Function;

@RestController
@RequiredArgsConstructor
@Tag(name = "Reviews", description = "Post a review (requires login); read reviews (public).")
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/api/reviews")
    public ResponseEntity<ApiResponse<ReviewResponse>> addReview(@Valid @RequestBody ReviewRequest request) {
        ReviewResponse review = reviewService.addReview(SecurityUtil.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Review added", review));
    }

    // public — shoppers should see reviews without logging in
    @GetMapping("/api/products/{productId}/reviews")
    public ResponseEntity<ApiResponse<PageResponse<ReviewResponse>>> listProductReviews(
            @PathVariable Long productId, Pageable pageable) {
        var page = reviewService.getByProduct(productId, pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }
}
