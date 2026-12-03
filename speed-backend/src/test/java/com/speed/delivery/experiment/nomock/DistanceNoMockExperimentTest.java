package com.speed.delivery.experiment.nomock;

import com.speed.delivery.service.impl.DistanceServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Phương án B (No-Mock) - DistanceServiceImpl lấy từ Spring Context thật.
 * Đối chứng 1-1 với {@code DistanceServiceImplTest} (Phương án A - Mock).
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] DistanceServiceImpl - Spring Context thật")
class DistanceNoMockExperimentTest extends AbstractNoMockExperiment {

    @Autowired private DistanceServiceImpl distanceService;

    @Test
    @DisplayName("DI-01: Hai điểm trùng nhau - khoảng cách = 0")
    void di01_samePoint_zeroDistance() {
        double result = distanceService.calculateDistance(10.776, 106.700, 10.776, 106.700);
        assertThat(result).isEqualTo(0.0);
    }

    @Test
    @DisplayName("DI-02: Q.1 → Q.3 TP.HCM - khoảng cách trong khoảng 1-5km")
    void di02_hcm_district1To3() {
        double result = distanceService.calculateDistance(10.7769, 106.7009, 10.7840, 106.6880);
        assertThat(result).isBetween(1.0, 5.0);
    }

    @Test
    @DisplayName("DI-03: Thời gian ước tính với 0km = 0 phút")
    void di03_estimateTime_zero() {
        assertThat(distanceService.estimateTimeMinutes(0)).isZero();
    }
}
