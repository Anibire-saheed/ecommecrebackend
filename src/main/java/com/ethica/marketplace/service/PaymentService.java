package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.PaymentConfirmRequest;
import com.ethica.marketplace.dto.response.PaymentResponse;

public interface PaymentService {
    // requestingUserId's own order, or an ADMIN — anyone else gets a 401.
    // Previously had NO check at all: any authenticated user could view any
    // order's payment by guessing the orderId.
    PaymentResponse getByOrderId(Long requestingUserId, Long orderId);

    // Manual confirm path (e.g. CASH_ON_DELIVERY, or testing) — now admin-only
    // at the route level (see PaymentController/SecurityConfig). Real gateway
    // callbacks should go through confirmFromWebhook below instead.
    PaymentResponse confirm(Long orderId, PaymentConfirmRequest request);

    // Called only by PaymentWebhookController after signature verification —
    // no user/role context, since the caller is the payment gateway itself.
    PaymentResponse confirmFromWebhook(Long orderId, PaymentConfirmRequest request);
}
