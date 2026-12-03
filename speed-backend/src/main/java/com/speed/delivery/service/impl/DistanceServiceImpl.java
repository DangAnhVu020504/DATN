package com.speed.delivery.service.impl;

import com.speed.delivery.config.DistancePolicy;
import com.speed.delivery.service.DistanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * DistanceService implementation.
 * Sử dụng công thức Haversine để tính khoảng cách.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DistanceServiceImpl implements DistanceService {

    private final DistancePolicy distancePolicy;

    @Override
    public double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double distance = distancePolicy.earthRadiusKm() * c;
        log.debug("Distance calculated: {}km", String.format("%.2f", distance));
        return Math.round(distance * 100.0) / 100.0;
    }

    @Override
    public int estimateTimeMinutes(double distanceKm) {
        return (int) Math.ceil((distanceKm / distancePolicy.averageSpeedKmh()) * 60);
    }
}
