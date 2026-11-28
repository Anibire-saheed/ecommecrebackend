package com.ethica.marketplace.service;

import com.ethica.marketplace.entity.Address;

import java.math.BigDecimal;

public interface ShippingService {
    // Address is accepted for future zone-based calculation (e.g. different
    // fees by state/city) — the current implementation is a flat fee with a
    // free-shipping threshold, both configurable via application.properties.
    BigDecimal calculateFee(Address address, BigDecimal subtotal);
}
