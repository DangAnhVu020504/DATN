package com.speed.delivery.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.delivery.distance")
public record DistancePolicy(
        @DefaultValue("6371.0") double earthRadiusKm,
        @DefaultValue("25.0") double averageSpeedKmh) {
}
