package com.speed.delivery.repository;

import com.speed.delivery.entity.Voucher;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("VoucherRepository JPA Tests")
class VoucherRepositoryTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 1, 12, 0);

    @Autowired
    private VoucherRepository voucherRepository;

    @Test
    @DisplayName("TC-REPO-VCH-HP-01: Tìm voucher theo mã trả đúng bản ghi")
    void findByCode_Found() {
        Voucher saved = voucherRepository.saveAndFlush(
                EntityFixtures.voucher("SPEED10", NOW.minusDays(1), NOW.plusDays(1)));

        assertThat(voucherRepository.findByCode("SPEED10"))
                .isPresent()
                .get()
                .extracting(Voucher::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-VCH-HP-02: findActiveVouchers chỉ trả voucher đang hiệu lực")
    void findActiveVouchers_OnlyActive() {
        Voucher active = EntityFixtures.voucher("ACTIVE", NOW.minusDays(1), NOW.plusDays(1));
        voucherRepository.saveAndFlush(active);
        Voucher inactive = EntityFixtures.voucher("INACTIVE", NOW.minusDays(1), NOW.plusDays(1));
        inactive.setIsActive(false);
        voucherRepository.saveAndFlush(inactive);
        voucherRepository.saveAndFlush(
                EntityFixtures.voucher("FUTURE", NOW.plusDays(1), NOW.plusDays(2)));
        voucherRepository.saveAndFlush(
                EntityFixtures.voucher("PAST", NOW.minusDays(2), NOW.minusDays(1)));
        Voucher exhausted = EntityFixtures.voucher("EXHAUSTED", NOW.minusDays(1), NOW.plusDays(1));
        exhausted.setUsageLimit(5);
        exhausted.setUsedCount(5);
        voucherRepository.saveAndFlush(exhausted);

        List<Voucher> vouchers = voucherRepository.findActiveVouchers(NOW);

        assertThat(vouchers).extracting(Voucher::getCode).containsExactly("ACTIVE");
    }

    @Test
    @DisplayName("TC-REPO-VCH-ED-01: Mã voucher không tồn tại trả Optional rỗng")
    void findByCode_Unknown() {
        assertThat(voucherRepository.findByCode("MISSING")).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-VCH-ED-02: Biên startDate/endDate bằng now vẫn active và loại voucher inactive")
    void findActiveVouchers_BoundaryAndInactive() {
        voucherRepository.saveAndFlush(EntityFixtures.voucher("START_NOW", NOW, NOW.plusDays(1)));
        voucherRepository.saveAndFlush(EntityFixtures.voucher("END_NOW", NOW.minusDays(1), NOW));
        Voucher inactive = EntityFixtures.voucher("INACTIVE_BOUNDARY", NOW, NOW);
        inactive.setIsActive(false);
        voucherRepository.saveAndFlush(inactive);

        List<Voucher> vouchers = voucherRepository.findActiveVouchers(NOW);

        assertThat(vouchers).extracting(Voucher::getCode)
                .containsExactlyInAnyOrder("START_NOW", "END_NOW");
    }

    @Test
    @DisplayName("TC-REPO-VCH-EX-01: Mã voucher trùng vi phạm unique constraint")
    void duplicateCode_Throws() {
        voucherRepository.saveAndFlush(
                EntityFixtures.voucher("DUPLICATE", NOW.minusDays(1), NOW.plusDays(1)));

        assertThatThrownBy(() -> voucherRepository.saveAndFlush(
                EntityFixtures.voucher("DUPLICATE", NOW.minusDays(1), NOW.plusDays(1))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
