package com.speed.delivery.config;

import java.math.BigDecimal;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.delivery.pricing")
public record PricingPolicy(
        @DefaultValue("15000") BigDecimal basePrice,
        @DefaultValue("5000") BigDecimal pricePerKm,
        @DefaultValue("5") BigDecimal weightThreshold,
        @DefaultValue("3000") BigDecimal weightSurchargePerKg,
        @DefaultValue("0.80") BigDecimal driverEarningRate) {
}
