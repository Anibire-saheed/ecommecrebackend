package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.CartItemRequest;
import com.ethica.marketplace.dto.response.CartItemResponse;
import com.ethica.marketplace.dto.response.CartResponse;
import com.ethica.marketplace.entity.Cart;
import com.ethica.marketplace.entity.CartItem;
import com.ethica.marketplace.entity.Inventory;
import com.ethica.marketplace.entity.ProductVariant;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.CartStatus;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.CartItemRepository;
import com.ethica.marketplace.repository.CartRepository;
import com.ethica.marketplace.repository.InventoryRepository;
import com.ethica.marketplace.repository.ProductVariantRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public CartResponse getMyCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse addItem(Long userId, CartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        ProductVariant variant = variantRepository.findById(request.getVariantId())
                .orElseThrow(() -> new ResourceNotFoundException("Product variant not found"));

        int availableStock = inventoryRepository.findByVariantId(variant.getId())
                .map(Inventory::getQuantity).orElse(0);
        if (availableStock < request.getQuantity()) {
            throw new IllegalStateException("Only " + availableStock + " left in stock");
        }

        CartItem item = cartItemRepository.findByCartIdAndVariantId(cart.getId(), variant.getId())
                .orElse(CartItem.builder().cart(cart).variant(variant).quantity(0).build());
        item.setQuantity(item.getQuantity() + request.getQuantity());
        cartItemRepository.save(item);

        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse updateItem(Long userId, Long cartItemId, int quantity) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = getOwnedItem(cart, cartItemId);

        if (quantity <= 0) {
            cartItemRepository.delete(item);
        } else {
            int availableStock = inventoryRepository.findByVariantId(item.getVariant().getId())
                    .map(Inventory::getQuantity).orElse(0);
            if (availableStock < quantity) {
                throw new IllegalStateException("Only " + availableStock + " left in stock");
            }
            item.setQuantity(quantity);
            cartItemRepository.save(item);
        }

        return toResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse removeItem(Long userId, Long cartItemId) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = getOwnedItem(cart, cartItemId);
        cartItemRepository.delete(item);
        return toResponse(cart);
    }

    // ---------- helpers ----------

    private Cart getOrCreateCart(Long userId) {
        // Actually creates one if missing — matches the method name, unlike
        // the previous version which just threw. ADMIN/STAFF accounts never
        // get a cart from signup (only AuthServiceImpl.signup does, for
        // BUYER/SELLER self-registration), so without this, any admin/staff
        // hitting a cart endpoint got a confusing "shouldn't happen" error
        // for a situation that, in fact, happens routinely.
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
                    Cart cart = Cart.builder().user(user).status(CartStatus.ACTIVE).build();
                    return cartRepository.save(cart);
                });
    }

    private CartItem getOwnedItem(Cart cart, Long cartItemId) {
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        if (!item.getCart().getId().equals(cart.getId())) {
            throw new UnauthorizedException("This cart item does not belong to you");
        }
        return item;
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = cartItemRepository.findByCartId(cart.getId()).stream()
                .map(CartItemResponse::fromEntity)
                .toList();
        return CartResponse.fromEntity(cart, items);
    }
}
