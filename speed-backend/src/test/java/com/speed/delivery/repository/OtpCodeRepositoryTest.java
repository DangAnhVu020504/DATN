package com.speed.delivery.repository;

import com.speed.delivery.entity.OtpCode;
import com.speed.delivery.entity.User;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("OtpCodeRepository JPA Tests")
class OtpCodeRepositoryTest {

    private static final String PURPOSE = "PASSWORD_RESET";
    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 1, 2, 3, 4, 5);

    @Autowired
    private OtpCodeRepository otpCodeRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TC-REPO-OTP-HP-01: Lấy OTP chưa dùng mới nhất đúng purpose")
    void findTopByUserIdAndPurposeAndIsUsedFalseOrderByCreatedAtDesc_NewestUnused() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("otp@speed.vn"));
        persistOtp(user, "111111", PURPOSE, false, BASE_TIME);
        OtpCode newest = persistOtp(user, "222222", PURPOSE, false, BASE_TIME.plusHours(2));
        persistOtp(user, "333333", PURPOSE, false, BASE_TIME.plusHours(1));

        OtpCode found = otpCodeRepository
                .findTopByUserIdAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(user.getId(), PURPOSE)
                .orElseThrow();

        assertThat(found.getId()).isEqualTo(newest.getId());
        assertThat(found.getCode()).isEqualTo("222222");
    }

    @Test
    @DisplayName("TC-REPO-OTP-ED-01: User không có OTP trả Optional rỗng")
    void findTopByUserIdAndPurposeAndIsUsedFalseOrderByCreatedAtDesc_None() {
        assertThat(otpCodeRepository
                .findTopByUserIdAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(999L, PURPOSE))
                .isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-OTP-ED-02: Bỏ qua OTP đã dùng và OTP khác purpose")
    void findTopByUserIdAndPurposeAndIsUsedFalseOrderByCreatedAtDesc_SkipsInvalid() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("otp-skip@speed.vn"));
        persistOtp(user, "444444", PURPOSE, true, BASE_TIME.plusHours(3));
        persistOtp(user, "555555", "EMAIL_VERIFICATION", false, BASE_TIME.plusHours(2));

        assertThat(otpCodeRepository
                .findTopByUserIdAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(user.getId(), PURPOSE))
                .isEmpty();
    }

    private OtpCode persistOtp(User user, String code, String purpose,
                               boolean used, LocalDateTime createdAt) {
        OtpCode otpCode = EntityFixtures.otpCode(user, code, purpose);
        otpCode.setIsUsed(used);
        otpCode = otpCodeRepository.saveAndFlush(otpCode);
        jdbcTemplate.update("UPDATE otp_codes SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(createdAt), otpCode.getId());
        entityManager.clear();
        return otpCode;
    }
}
