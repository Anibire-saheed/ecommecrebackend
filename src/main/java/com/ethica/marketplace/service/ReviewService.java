package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.ReviewRequest;
import com.ethica.marketplace.dto.response.ReviewResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReviewService {
    ReviewResponse addReview(Long userId, ReviewRequest request);
    Page<ReviewResponse> getByProduct(Long productId, Pageable pageable);
}
