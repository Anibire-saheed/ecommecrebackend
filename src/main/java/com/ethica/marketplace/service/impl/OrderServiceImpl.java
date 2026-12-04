package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.CheckoutRequest;
import com.ethica.marketplace.dto.response.OrderItemResponse;
import com.ethica.marketplace.dto.response.OrderResponse;
import com.ethica.marketplace.dto.response.OrderTrackingResponse;
import com.ethica.marketplace.dto.response.SellerOrderItemResponse;
import com.ethica.marketplace.entity.*;
import com.ethica.marketplace.entity.enums.CartStatus;
import com.ethica.marketplace.entity.enums.OrderStatus;
import com.ethica.marketplace.entity.enums.PaymentStatus;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.*;
import com.ethica.marketplace.service.CouponService;
import com.ethica.marketplace.service.OrderService;
import com.ethica.marketplace.service.MailService;
import com.ethica.marketplace.service.ShippingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final ShippingService shippingService;
    private final CouponService couponService;
    private final MailService mailService;

    @Override
    @Transactional
    public OrderResponse checkout(Long userId, CheckoutRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Address address = addressRepository.findById(request.getAddressId())
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        if (!address.getUser().getId().equals(userId)) {
            throw new UnauthorizedException("This address does not belong to you");
        }
        // No verification gate here anymore — addresses are accepted on
        // input (see AddressServiceImpl), so there's nothing to check.

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));
        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Cart is empty");
        }

        // check + reserve stock for every line before creating anything,
        // so a failure partway through doesn't leave a half-decremented order
        for (CartItem item : cartItems) {
            Inventory inv = inventoryRepository.findByVariantId(item.getVariant().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Inventory record missing for a cart item"));
            if (inv.getQuantity() < item.getQuantity()) {
                throw new IllegalStateException(
                        "Insufficient stock for SKU " + item.getVariant().getSku());
            }
        }

        // subtotal first — shipping's free-above threshold and a coupon's
        // minOrderAmount both need it, and it has to be known before any
        // order row exists
        BigDecimal subtotal = cartItems.stream()
                .map(item -> item.getVariant().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal shippingFee = shippingService.calculateFee(address, subtotal);

        BigDecimal discountAmount = BigDecimal.ZERO;
        String appliedCouponCode = null;
        Coupon coupon = null;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            // throws IllegalStateException (-> 400) with a clear reason if
            // invalid/expired/exhausted/below minimum — surfaces to the buyer
            // before anything is persisted
            coupon = couponService.validateForUse(request.getCouponCode(), subtotal);
            discountAmount = couponService.computeDiscount(coupon, subtotal);
            appliedCouponCode = coupon.getCode();
        }

        BigDecimal total = subtotal.add(shippingFee).subtract(discountAmount);
        if (total.compareTo(BigDecimal.ZERO) < 0) {
            total = BigDecimal.ZERO;
        }

        OrderRecord order = OrderRecord.builder()
                .user(user)
                .shippingAddress(address)
                .status(OrderStatus.PLACED)
                .subtotal(subtotal)
                .shippingFee(shippingFee)
                .discountAmount(discountAmount)
                .couponCode(appliedCouponCode)
                .totalAmount(total)
                .build();
        order = orderRepository.save(order);

        for (CartItem item : cartItems) {
            // @Version on Inventory protects against lost updates if two
            // checkouts race for the same variant concurrently
            Inventory inv = inventoryRepository.findByVariantId(item.getVariant().getId()).orElseThrow();
            inv.setQuantity(inv.getQuantity() - item.getQuantity());
            inventoryRepository.save(inv);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .variant(item.getVariant())
                    .quantity(item.getQuantity())
                    .priceAtPurchase(item.getVariant().getPrice())
                    .build();
            orderItemRepository.save(orderItem);
        }

        if (coupon != null) {
            couponService.recordUsage(coupon);
        }

        Payment payment = Payment.builder()
                .order(order)
                .method(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .amount(total)
                .build();
        paymentRepository.save(payment);

        // clear the cart and leave it ready for the next shopping session
        cartItemRepository.deleteAll(cartItems);
        cart.setStatus(CartStatus.CHECKED_OUT);
        cartRepository.save(cart);

        Cart newCart = Cart.builder().user(user).status(CartStatus.ACTIVE).build();
        cartRepository.save(newCart);

        List<Map<String, Object>> emailItems = cartItems.stream().map(item -> {
            Map<String, Object> emailItem = new HashMap<>();
            emailItem.put("name", item.getVariant().getProduct().getName());
            emailItem.put("quantity", item.getQuantity());
            emailItem.put("price", item.getVariant().getPrice());
            return emailItem;
        }).toList();
        mailService.sendTemplate(user.getEmail(), "MarketHub order confirmation", "email/order-confirmation", Map.of(
                "name", user.getFirstName() == null ? "there" : user.getFirstName(),
                "orderId", order.getId(),
                "items", emailItems,
                "total", total));

        return toResponse(order);
    }

    @Override
    public OrderResponse getOrder(Long userId, Long orderId) {
        return toResponse(getOwnedOrder(userId, orderId));
    }

    @Override
    public OrderTrackingResponse trackOrder(Long userId, Long orderId) {
        OrderRecord order = getOwnedOrder(userId, orderId);
        OrderStatus current = order.getStatus();

        List<OrderStatus> standardFlow = List.of(
                OrderStatus.PLACED, OrderStatus.CONFIRMED, OrderStatus.SHIPPED, OrderStatus.DELIVERED);
        int currentIdx = standardFlow.indexOf(current);

        List<OrderTrackingResponse.TrackingStep> steps = new java.util.ArrayList<>();
        for (int i = 0; i < standardFlow.size(); i++) {
            OrderStatus stepStatus = standardFlow.get(i);
            boolean completed = currentIdx >= 0 && i <= currentIdx;
            steps.add(OrderTrackingResponse.TrackingStep.builder()
                    .status(stepStatus)
                    .label(switch (stepStatus) {
                        case PLACED -> "Order Placed";
                        case CONFIRMED -> "Order Confirmed";
                        case SHIPPED -> "Shipped";
                        case DELIVERED -> "Delivered";
                        default -> stepStatus.name();
                    })
                    .completed(completed)
                    .current(stepStatus == current)
                    .build());
        }

        if (current == OrderStatus.CANCELLED || current == OrderStatus.RETURNED) {
            steps.add(OrderTrackingResponse.TrackingStep.builder()
                    .status(current)
                    .label(current == OrderStatus.CANCELLED ? "Order Cancelled" : "Order Returned")
                    .completed(true)
                    .current(true)
                    .build());
        }

        return OrderTrackingResponse.builder()
                .orderId(order.getId())
                .currentStatus(current)
                .placedAt(order.getCreatedAt())
                .lastUpdatedAt(order.getUpdatedAt())
                .shippingCity(order.getShippingAddress().getCity())
                .shippingState(order.getShippingAddress().getState())
                .steps(steps)
                .build();
    }

    private OrderRecord getOwnedOrder(Long userId, Long orderId) {
        OrderRecord order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getId().equals(userId)) {
            throw new UnauthorizedException("This order does not belong to you");
        }
        return order;
    }

    @Override
    public Page<OrderResponse> getMyOrders(Long userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable).map(this::toResponse);
    }

    @Override
    @Transactional
    public OrderResponse updateStatus(Long orderId, OrderStatus status) {
        OrderRecord order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        // route through the same restock logic as buyer-cancel / payment-failure
        // cancel, so an admin setting CANCELLED here can never leave stock
        // decremented on a dead order
        if (status == OrderStatus.CANCELLED && order.getStatus() != OrderStatus.CANCELLED) {
            restockAndCancel(order);
            return toResponse(order);
        }

        order.setStatus(status);
        order = orderRepository.save(order);
        return toResponse(order);
    }

    @Override
    public Page<OrderResponse> getAllForStaff(Pageable pageable) {
        return orderRepository.findAll(pageable).map(this::toResponse);
    }

    @Override
    public Page<SellerOrderItemResponse> getSellerOrderItems(Long sellerUserId, Pageable pageable) {
        return orderItemRepository.findByVariant_Product_Seller_UserId(sellerUserId, pageable)
                .map(SellerOrderItemResponse::fromEntity);
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long userId, Long orderId) {
        OrderRecord order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getId().equals(userId)) {
            throw new UnauthorizedException("This order does not belong to you");
        }
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new IllegalStateException(
                    "This order can no longer be cancelled — it's already " + order.getStatus());
        }

        restockAndCancel(order);
        return toResponse(order);
    }

    @Override
    @Transactional
    public void cancelAndRestock(Long orderId) {
        OrderRecord order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return; // already handled — avoid double-restocking
        }
        restockAndCancel(order);
    }

    private void restockAndCancel(OrderRecord order) {
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        for (OrderItem item : items) {
            Inventory inv = inventoryRepository.findByVariantId(item.getVariant().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Inventory record missing for an order item"));
            inv.setQuantity(inv.getQuantity() + item.getQuantity());
            inventoryRepository.save(inv);
        }
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);

        // Keep the payment row consistent with the order — without this, a
        // buyer-cancelled or admin-force-cancelled order could leave its
        // payment sitting at PENDING forever. Only touches PENDING: if it's
        // already SUCCESSFUL, that's a real charge that needs an actual
        // refund (not automated here — no real gateway is wired in, see
        // README), so it's left alone rather than silently relabeled.
        paymentRepository.findByOrderId(order.getId()).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.FAILED);
                paymentRepository.save(payment);
            }
        });
    }

    private OrderResponse toResponse(OrderRecord order) {
        List<OrderItemResponse> items = orderItemRepository.findByOrderId(order.getId()).stream()
                .map(OrderItemResponse::fromEntity)
                .toList();
        return OrderResponse.fromEntity(order, items);
    }
}
