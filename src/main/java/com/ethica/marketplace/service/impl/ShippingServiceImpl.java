package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.entity.Address;
import com.ethica.marketplace.service.ShippingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class ShippingServiceImpl implements ShippingService {

    @Value("${app.shipping.flat-fee:1500}")
    private BigDecimal flatFee;

    @Value("${app.shipping.free-above:50000}")
    private BigDecimal freeAboveThreshold;

    @Override
    public BigDecimal calculateFee(Address address, BigDecimal subtotal) {
        if (subtotal.compareTo(freeAboveThreshold) >= 0) {
            return BigDecimal.ZERO;
        }
        return flatFee;
    }
}
