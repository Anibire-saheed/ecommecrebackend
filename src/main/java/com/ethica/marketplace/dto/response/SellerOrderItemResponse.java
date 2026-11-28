package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.OrderItem;
import com.ethica.marketplace.entity.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Deliberately leaner than the buyer-facing OrderResponse — a seller needs
// enough to fulfill their part of an order (what, how many, ship to which
// city/state) without seeing the buyer's full name, email, phone, exact
// street address, or payment details. Privacy-by-default for the other
// party in the transaction, same spirit as not giving ADMIN full access to
// a seller's internals without explicit scopes.
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SellerOrderItemResponse {
    private Long orderId;
    private OrderStatus orderStatus;
    private LocalDateTime orderCreatedAt;
    private String sku;
    private String productName;
    private int quantity;
    private BigDecimal priceAtPurchase;
    private BigDecimal lineTotal;
    private String buyerFirstName;
    private String shipToCity;
    private String shipToState;

    public static SellerOrderItemResponse fromEntity(OrderItem item) {
        BigDecimal lineTotal = item.getPriceAtPurchase().multiply(BigDecimal.valueOf(item.getQuantity()));
        return SellerOrderItemResponse.builder()
                .orderId(item.getOrder().getId())
                .orderStatus(item.getOrder().getStatus())
                .orderCreatedAt(item.getOrder().getCreatedAt())
                .sku(item.getVariant().getSku())
                .productName(item.getVariant().getProduct().getName())
                .quantity(item.getQuantity())
                .priceAtPurchase(item.getPriceAtPurchase())
                .lineTotal(lineTotal)
                .buyerFirstName(item.getOrder().getUser().getFirstName())
                .shipToCity(item.getOrder().getShippingAddress().getCity())
                .shipToState(item.getOrder().getShippingAddress().getState())
                .build();
    }
}
