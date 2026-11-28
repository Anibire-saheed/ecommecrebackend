package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderTrackingResponse {
    private Long orderId;
    private OrderStatus currentStatus;
    private LocalDateTime placedAt;
    private LocalDateTime lastUpdatedAt;
    private String shippingCity;
    private String shippingState;
    private List<TrackingStep> steps;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrackingStep {
        private OrderStatus status;
        private String label;
        private boolean completed;
        private boolean current;
    }
}
