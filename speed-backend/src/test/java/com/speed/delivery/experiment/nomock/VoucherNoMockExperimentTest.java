package com.speed.delivery.experiment.nomock;

import com.speed.delivery.entity.Voucher;
import com.speed.delivery.enums.DiscountType;
import com.speed.delivery.exception.BadRequestException;
import com.speed.delivery.exception.VoucherExpiredException;
import com.speed.delivery.repository.VoucherRepository;
import com.speed.delivery.service.impl.VoucherServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phương án B (No-Mock) - VoucherServiceImpl với Repository thật + H2.
 * Đối chứng 1-1 với {@code VoucherServiceImplTest} (Phương án A - Mock).
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] VoucherServiceImpl - Repository thật + H2")
class VoucherNoMockExperimentTest extends AbstractNoMockExperiment {

    @Autowired private VoucherServiceImpl voucherService;
    @Autowired private VoucherRepository voucherRepository;

    private Voucher percentVoucher(String code) {
        return Voucher.builder()
                .code(code)
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(BigDecimal.valueOf(20))
                .maxDiscount(BigDecimal.valueOf(10000))
                .minOrderValue(BigDecimal.valueOf(30000))
                .usageLimit(100)
                .usedCount(5)
                .isActive(true)
                .startDate(LocalDateTime.now().minusDays(1))
                .endDate(LocalDateTime.now().plusDays(30))
                .build();
    }

    @Test
    @DisplayName("VO-01: Kiểm tra voucher hợp lệ - được chấp nhận")
    void vo01_validate_success() {
        voucherRepository.save(percentVoucher("SALE20"));

        Voucher result = voucherService.validateVoucher("SALE20", BigDecimal.valueOf(50000));

        assertThat(result.getCode()).isEqualTo("SALE20");
    }

    @Test
    @DisplayName("VO-02: Voucher đã hết hạn - VoucherExpiredException")
    void vo02_validate_expired() {
        Voucher voucher = percentVoucher("EXPIRED");
        voucher.setEndDate(LocalDateTime.now().minusDays(1));
        voucherRepository.save(voucher);

        assertThatThrownBy(() -> voucherService.validateVoucher("EXPIRED", BigDecimal.valueOf(50000)))
                .isInstanceOf(VoucherExpiredException.class);
    }

    @Test
    @DisplayName("VO-03: Giá trị đơn thấp hơn minOrderValue - BadRequestException")
    void vo03_validate_belowMinOrder() {
        voucherRepository.save(percentVoucher("SALE20"));

        assertThatThrownBy(() -> voucherService.validateVoucher("SALE20", BigDecimal.valueOf(10000)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("tối thiểu");
    }

    @Test
    @DisplayName("VO-04: Voucher đã hết lượt sử dụng - BadRequestException")
    void vo04_validate_usageLimitReached() {
        Voucher voucher = percentVoucher("LIMITED");
        voucher.setUsedCount(100);
        voucherRepository.save(voucher);

        assertThatThrownBy(() -> voucherService.validateVoucher("LIMITED", BigDecimal.valueOf(50000)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("hết lượt");
    }

    @Test
    @DisplayName("VO-05: Áp dụng voucher phần trăm chạm maxDiscount - không vượt trần, usedCount tăng")
    void vo05_apply_percentageMaxDiscount() {
        Voucher voucher = voucherRepository.save(percentVoucher("SALE20"));

        BigDecimal discount = voucherService.applyVoucher(voucher, BigDecimal.valueOf(100000));

        assertThat(discount).isEqualByComparingTo("10000");
        assertThat(voucherRepository.findById(voucher.getId()).orElseThrow().getUsedCount())
                .isEqualTo(6);
    }
}
