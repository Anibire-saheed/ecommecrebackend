package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.OrderRecord;
import com.ethica.marketplace.entity.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {
    private Long id;
    private OrderStatus status;
    private BigDecimal subtotal;
    private BigDecimal shippingFee;
    private BigDecimal discountAmount;
    private String couponCode;
    private BigDecimal totalAmount;
    private Long addressId;
    private List<OrderItemResponse> items;
    private LocalDateTime createdAt;

    public static OrderResponse fromEntity(OrderRecord order, List<OrderItemResponse> items) {
        return OrderResponse.builder()
                .id(order.getId())
                .status(order.getStatus())
                .subtotal(order.getSubtotal())
                .shippingFee(order.getShippingFee())
                .discountAmount(order.getDiscountAmount())
                .couponCode(order.getCouponCode())
                .totalAmount(order.getTotalAmount())
                .addressId(order.getShippingAddress().getId())
                .items(items)
                .createdAt(order.getCreatedAt())
                .build();
    }
}
