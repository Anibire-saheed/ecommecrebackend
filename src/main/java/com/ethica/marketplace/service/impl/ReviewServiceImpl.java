package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.ReviewRequest;
import com.ethica.marketplace.dto.response.ReviewResponse;
import com.ethica.marketplace.entity.Product;
import com.ethica.marketplace.entity.Review;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.repository.ProductRepository;
import com.ethica.marketplace.repository.ReviewRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.ReviewService;
import com.ethica.marketplace.util.HtmlSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final HtmlSanitizer htmlSanitizer;

    // A new review changes the product's averageRating/reviewCount, which
    // ProductServiceImpl.getById caches — without this, a cached product
    // would keep showing its old rating until the 10-minute TTL expired.
    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#request.productId")
    public ReviewResponse addReview(Long userId, ReviewRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        Review review = Review.builder()
                .user(user)
                .product(product)
                .rating(request.getRating())
                .comment(htmlSanitizer.stripTags(request.getComment()))
                .build();
        review = reviewRepository.save(review);

        return ReviewResponse.fromEntity(review);
    }

    @Override
    public Page<ReviewResponse> getByProduct(Long productId, Pageable pageable) {
        return reviewRepository.findByProductId(productId, pageable).map(ReviewResponse::fromEntity);
    }
}
