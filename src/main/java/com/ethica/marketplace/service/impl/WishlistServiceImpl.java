package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.response.WishlistItemResponse;
import com.ethica.marketplace.entity.Product;
import com.ethica.marketplace.entity.ProductImage;
import com.ethica.marketplace.entity.ProductVariant;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.WishlistItem;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.repository.ProductImageRepository;
import com.ethica.marketplace.repository.ProductRepository;
import com.ethica.marketplace.repository.ProductVariantRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.repository.WishlistItemRepository;
import com.ethica.marketplace.service.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WishlistServiceImpl implements WishlistService {

    private final WishlistItemRepository wishlistItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository productImageRepository;

    @Override
    @Transactional
    public void add(Long userId, Long productId) {
        if (wishlistItemRepository.existsByUserIdAndProductId(userId, productId)) {
            return; // idempotent — already saved, nothing to do
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        wishlistItemRepository.save(WishlistItem.builder().user(user).product(product).build());
    }

    @Override
    @Transactional
    public void remove(Long userId, Long productId) {
        wishlistItemRepository.findByUserIdAndProductId(userId, productId)
                .ifPresent(wishlistItemRepository::delete);
    }

    @Override
    public Page<WishlistItemResponse> getMyWishlist(Long userId, Pageable pageable) {
        return wishlistItemRepository.findByUserId(userId, pageable).map(item -> {
            Long productId = item.getProduct().getId();
            var fromPrice = variantRepository.findFirstByProductIdOrderByPriceAsc(productId)
                    .map(ProductVariant::getPrice)
                    .orElse(null);
            var thumbnailUrl = productImageRepository.findByProductIdOrderBySortOrderAsc(productId)
                    .stream().findFirst()
                    .map(ProductImage::getImageUrl)
                    .orElse(null);
            return WishlistItemResponse.fromEntity(item, fromPrice, thumbnailUrl);
        });
    }

    @Override
    public boolean isWishlisted(Long userId, Long productId) {
        return wishlistItemRepository.existsByUserIdAndProductId(userId, productId);
    }
}
