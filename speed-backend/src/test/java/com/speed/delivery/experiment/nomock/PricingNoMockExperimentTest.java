package com.speed.delivery.experiment.nomock;

import com.speed.delivery.service.impl.PricingServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Phương án B (No-Mock) - PricingServiceImpl lấy từ Spring Context thật.
 * Đối chứng 1-1 với {@code PricingServiceImplTest} (Phương án A - Mock).
 *
 * <p>PricingServiceImpl không có dependency; nhóm No-Mock vẫn nạp context để giữ
 * cùng điều kiện đo với các lớp còn lại.</p>
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] PricingServiceImpl - Spring Context thật")
class PricingNoMockExperimentTest extends AbstractNoMockExperiment {

    @Autowired private PricingServiceImpl pricingService;

    @Test
    @DisplayName("PR-01: Giá cơ bản luôn = 15.000đ")
    void pr01_calculateBasePrice() {
        assertThat(pricingService.calculateBasePrice()).isEqualTo(new BigDecimal("15000"));
    }

    @Test
    @DisplayName("PR-02: Giá theo khoảng cách - 1km → 5.000đ")
    void pr02_distancePrice_oneKm() {
        assertThat(pricingService.calculateDistancePrice(1.0)).isEqualTo(new BigDecimal("5000"));
    }

    @ParameterizedTest(name = "{0}kg → {1}đ phụ phí")
    @CsvSource({"5.1, 300", "7.0, 6000", "15.0, 30000", "20.0, 45000"})
    @DisplayName("PR-03: Phụ phí cân nặng - các mức vượt ngưỡng")
    void pr03_weightSurcharge_parametrized(double weight, long expectedSurcharge) {
        BigDecimal result = pricingService.calculateWeightSurcharge(BigDecimal.valueOf(weight));
        assertThat(result.longValue()).isEqualTo(expectedSurcharge);
    }

    @Test
    @DisplayName("PR-04: Phụ phí cân nặng tại ngưỡng 5kg = 0")
    void pr04_weightSurcharge_exactThreshold() {
        assertThat(pricingService.calculateWeightSurcharge(BigDecimal.valueOf(5)))
                .isEqualTo(BigDecimal.ZERO);
    }
}
