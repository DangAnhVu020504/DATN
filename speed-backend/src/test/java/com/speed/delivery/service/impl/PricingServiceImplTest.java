package com.speed.delivery.service.impl;

import com.speed.delivery.config.PricingPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

/**
 * Unit Tests cho PricingServiceImpl - 20 test cases.
 * Ki?m th? quy t?c t?nh gi? v?i bi?u ph? th?t ho?c gi? l?p.
 * Minh há»a: @ParameterizedTest, @CsvSource, boundary testing.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("PricingServiceImpl Unit Tests")
class PricingServiceImplTest {

    @Mock private PricingPolicy policy;

    private PricingServiceImpl pricingService;

    @BeforeEach
    void setUp() {
        pricingService = new PricingServiceImpl(new PricingPolicy(
                new BigDecimal("15000"), new BigDecimal("5000"), new BigDecimal("5"),
                new BigDecimal("3000"), new BigDecimal("0.80")));
    }

    // ===== BASE PRICE =====
    @Nested @DisplayName("Base Price") class BasePriceTests {
        @Test @DisplayName("Base price luÃ´n = 15,000â‚«")
        @Tag("exp-mock")
        void calculateBasePrice() {
            given(policy.basePrice()).willReturn(new BigDecimal("15000"));
            assertThat(new PricingServiceImpl(policy).calculateBasePrice()).isEqualTo(new BigDecimal("15000"));
            then(policy).should().basePrice();
        }
    }

    // ===== DISTANCE PRICE =====
    @Nested @DisplayName("Distance Price") class DistancePriceTests {
        @Test @DisplayName("0km â†’ 0â‚«")
        void distancePrice_Zero() {
            assertThat(pricingService.calculateDistancePrice(0)).isEqualTo(BigDecimal.ZERO.setScale(0));
        }

        @Test @DisplayName("1km â†’ 5,000â‚«")
        @Tag("exp-mock")
        void distancePrice_OneKm() {
            given(policy.pricePerKm()).willReturn(new BigDecimal("5000"));
            assertThat(new PricingServiceImpl(policy).calculateDistancePrice(1.0))
                    .isEqualTo(new BigDecimal("5000"));
        }

        @ParameterizedTest(name = "{0}km â†’ {1}â‚«")
        @CsvSource({"2.0, 10000", "5.0, 25000", "10.0, 50000", "0.5, 2500"})
        @DisplayName("Distance price calculation")
        void distancePrice_Parametrized(double km, long expectedPrice) {
            BigDecimal result = pricingService.calculateDistancePrice(km);
            assertThat(result.longValue()).isEqualTo(expectedPrice);
        }
    }

    // ===== WEIGHT SURCHARGE =====
    @Nested @DisplayName("Weight Surcharge") class WeightTests {
        @Test @DisplayName("null weight â†’ 0â‚« surcharge")
        void weightSurcharge_Null() {
            assertThat(pricingService.calculateWeightSurcharge(null)).isEqualTo(BigDecimal.ZERO);
        }

        @Test @DisplayName("â‰¤5kg â†’ 0â‚« surcharge")
        void weightSurcharge_UnderThreshold() {
            assertThat(pricingService.calculateWeightSurcharge(BigDecimal.valueOf(3))).isEqualTo(BigDecimal.ZERO);
            assertThat(pricingService.calculateWeightSurcharge(BigDecimal.valueOf(5))).isEqualTo(BigDecimal.ZERO);
        }

        @Test @DisplayName("5kg (boundary) â†’ 0â‚« surcharge")
        @Tag("exp-mock")
        void weightSurcharge_ExactThreshold() {
            given(policy.weightThreshold()).willReturn(new BigDecimal("5"));
            assertThat(new PricingServiceImpl(policy).calculateWeightSurcharge(BigDecimal.valueOf(5)))
                    .isEqualTo(BigDecimal.ZERO);
            then(policy).should(never()).weightSurchargePerKg();
        }

        @Test @DisplayName("6kg â†’ 3,000â‚« surcharge (1kg excess)")
        void weightSurcharge_OneKgOver() {
            BigDecimal result = pricingService.calculateWeightSurcharge(BigDecimal.valueOf(6));
            assertThat(result).isEqualTo(new BigDecimal("3000"));
        }

        @Test @DisplayName("10kg â†’ 15,000â‚« surcharge (5kg excess)")
        void weightSurcharge_FiveKgOver() {
            BigDecimal result = pricingService.calculateWeightSurcharge(BigDecimal.valueOf(10));
            assertThat(result).isEqualTo(new BigDecimal("15000"));
        }

        @ParameterizedTest(name = "{0}kg â†’ {1}â‚« surcharge")
        @CsvSource({"5.1, 300", "7.0, 6000", "15.0, 30000", "20.0, 45000"})
        @DisplayName("Weight surcharge parametrized")
        @Tag("exp-mock")
        void weightSurcharge_Parametrized(double weight, long expectedSurcharge) {
            given(policy.weightThreshold()).willReturn(new BigDecimal("5"));
            given(policy.weightSurchargePerKg()).willReturn(new BigDecimal("3000"));
            BigDecimal result = new PricingServiceImpl(policy).calculateWeightSurcharge(BigDecimal.valueOf(weight));
            assertThat(result.longValue()).isEqualTo(expectedSurcharge);
        }
    }

    // ===== TOTAL DELIVERY PRICE =====
    @Nested @DisplayName("Total Delivery Price") class TotalPriceTests {
        @Test @DisplayName("5km, 2kg â†’ base + distance + 0 surcharge")
        void totalPrice_NormalOrder() {
            BigDecimal result = pricingService.calculateDeliveryPrice(5.0, BigDecimal.valueOf(2));
            // 15000 + 25000 + 0 = 40000
            assertThat(result).isEqualTo(new BigDecimal("40000"));
        }

        @Test @DisplayName("10km, 8kg â†’ base + distance + weight surcharge")
        void totalPrice_HeavyOrder() {
            BigDecimal result = pricingService.calculateDeliveryPrice(10.0, BigDecimal.valueOf(8));
            // 15000 + 50000 + 9000 = 74000
            assertThat(result).isEqualTo(new BigDecimal("74000"));
        }

        @Test @DisplayName("0km, 0kg â†’ only base price")
        void totalPrice_ZeroDistance() {
            BigDecimal result = pricingService.calculateDeliveryPrice(0, BigDecimal.ZERO);
            assertThat(result).isEqualTo(new BigDecimal("15000"));
        }
    }

    // ===== DRIVER EARNINGS =====
    @Nested @DisplayName("Driver Earnings") class EarningsTests {
        @Test @DisplayName("40,000â‚« â†’ 32,000â‚« earnings (80%)")
        void driverEarnings_Normal() {
            assertThat(pricingService.calculateDriverEarnings(BigDecimal.valueOf(40000)))
                    .isEqualTo(new BigDecimal("32000"));
        }

        @Test @DisplayName("0â‚« â†’ 0â‚« earnings")
        void driverEarnings_Zero() {
            assertThat(pricingService.calculateDriverEarnings(BigDecimal.ZERO))
                    .isEqualTo(new BigDecimal("0"));
        }

        @Test @DisplayName("100,000â‚« â†’ 80,000â‚« earnings")
        void driverEarnings_Large() {
            assertThat(pricingService.calculateDriverEarnings(BigDecimal.valueOf(100000)))
                    .isEqualTo(new BigDecimal("80000"));
        }
    }
}
