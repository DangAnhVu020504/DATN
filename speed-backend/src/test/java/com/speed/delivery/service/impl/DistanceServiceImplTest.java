package com.speed.delivery.service.impl;

import com.speed.delivery.config.DistancePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

/**
 * Unit Tests cho DistanceServiceImpl - 10 test cases.
 * Ki?m th? c?ng th?c Haversine v? ??c l??ng th?i gian v?i c?u h?nh th?t ho?c gi? l?p.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DistanceServiceImpl Unit Tests")
class DistanceServiceImplTest {

    @Mock private DistancePolicy policy;

    private DistanceServiceImpl distanceService;

    @BeforeEach
    void setUp() {
        distanceService = new DistanceServiceImpl(new DistancePolicy(6371.0, 25.0));
    }

    @Test @DisplayName("Khoáº£ng cÃ¡ch giá»¯a 2 Ä‘iá»ƒm trÃ¹ng nhau = 0")
    @Tag("exp-mock")
    void samePoint_ZeroDistance() {
        given(policy.earthRadiusKm()).willReturn(6371.0);
        double result = new DistanceServiceImpl(policy)
                .calculateDistance(10.776, 106.700, 10.776, 106.700);
        assertThat(result).isEqualTo(0.0);
        then(policy).should().earthRadiusKm();
    }

    @Test @DisplayName("Q.1 â†’ Q.3 HCM (~3-4km)")
    @Tag("exp-mock")
    void hcm_District1To3() {
        given(policy.earthRadiusKm()).willReturn(6371.0);
        double result = new DistanceServiceImpl(policy)
                .calculateDistance(10.7769, 106.7009, 10.7840, 106.6880);
        assertThat(result).isBetween(1.0, 5.0);
    }

    @Test @DisplayName("HCM â†’ HÃ  Ná»™i (~1200km)")
    void hcm_ToHanoi() {
        double result = distanceService.calculateDistance(10.7769, 106.7009, 21.0285, 105.8542);
        assertThat(result).isBetween(1100.0, 1300.0);
    }

    @ParameterizedTest(name = "({0},{1}) â†’ ({2},{3})")
    @CsvSource({
        "0, 0, 0, 1, 111.19",    // ~111km per degree longitude at equator
        "0, 0, 1, 0, 111.19",    // ~111km per degree latitude
    })
    @DisplayName("Khoáº£ng cÃ¡ch xáº¥p xá»‰ 111km/degree")
    void degreeApproximation(double lat1, double lon1, double lat2, double lon2, double expected) {
        double result = distanceService.calculateDistance(lat1, lon1, lat2, lon2);
        assertThat(result).isCloseTo(expected, within(1.0));
    }

    @Test @DisplayName("Estimate time - 25km â†’ ~60 phÃºt")
    void estimateTime_25km() {
        int minutes = distanceService.estimateTimeMinutes(25.0);
        assertThat(minutes).isEqualTo(60);
    }

    @Test @DisplayName("Estimate time - 5km â†’ ~12 phÃºt")
    void estimateTime_5km() {
        int minutes = distanceService.estimateTimeMinutes(5.0);
        assertThat(minutes).isEqualTo(12);
    }

    @Test @DisplayName("Estimate time - 0km â†’ 0 phÃºt")
    @Tag("exp-mock")
    void estimateTime_Zero() {
        given(policy.averageSpeedKmh()).willReturn(25.0);
        int minutes = new DistanceServiceImpl(policy).estimateTimeMinutes(0);
        assertThat(minutes).isEqualTo(0);
        then(policy).should().averageSpeedKmh();
    }

    @Test @DisplayName("Khoáº£ng cÃ¡ch luÃ´n dÆ°Æ¡ng")
    void distance_AlwaysPositive() {
        double result = distanceService.calculateDistance(10.0, 106.0, 11.0, 107.0);
        assertThat(result).isPositive();
    }

    @Test @DisplayName("Khoáº£ng cÃ¡ch Ä‘á»‘i xá»©ng (Aâ†’B = Bâ†’A)")
    void distance_Symmetric() {
        double ab = distanceService.calculateDistance(10.776, 106.700, 21.028, 105.854);
        double ba = distanceService.calculateDistance(21.028, 105.854, 10.776, 106.700);
        assertThat(ab).isEqualTo(ba);
    }
}
