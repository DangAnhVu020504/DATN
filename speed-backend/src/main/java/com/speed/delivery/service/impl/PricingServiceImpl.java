package com.speed.delivery.service.impl;

import com.speed.delivery.config.PricingPolicy;
import com.speed.delivery.service.PricingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * PricingService implementation - Tính giá giao hàng.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PricingServiceImpl implements PricingService {

    private final PricingPolicy pricingPolicy;

    @Override
    public BigDecimal calculateDeliveryPrice(double distanceKm, BigDecimal weight) {
        BigDecimal base = calculateBasePrice();
        BigDecimal distance = calculateDistancePrice(distanceKm);
        BigDecimal weightSurcharge = calculateWeightSurcharge(weight);
        return base.add(distance).add(weightSurcharge).setScale(0, RoundingMode.CEILING);
    }

    @Override
    public BigDecimal calculateBasePrice() {
        return pricingPolicy.basePrice();
    }

    @Override
    public BigDecimal calculateDistancePrice(double distanceKm) {
        return pricingPolicy.pricePerKm().multiply(BigDecimal.valueOf(distanceKm))
                .setScale(0, RoundingMode.CEILING);
    }

    @Override
    public BigDecimal calculateWeightSurcharge(BigDecimal weight) {
        if (weight == null || weight.compareTo(pricingPolicy.weightThreshold()) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal excess = weight.subtract(pricingPolicy.weightThreshold());
        return excess.multiply(pricingPolicy.weightSurchargePerKg()).setScale(0, RoundingMode.CEILING);
    }

    @Override
    public BigDecimal calculateDriverEarnings(BigDecimal totalPrice) {
        return totalPrice.multiply(pricingPolicy.driverEarningRate()).setScale(0, RoundingMode.FLOOR);
    }
}
