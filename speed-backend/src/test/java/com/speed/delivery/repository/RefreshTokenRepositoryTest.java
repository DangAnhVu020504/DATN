package com.speed.delivery.repository;

import com.speed.delivery.entity.RefreshToken;
import com.speed.delivery.entity.User;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("RefreshTokenRepository JPA Tests")
class RefreshTokenRepositoryTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("TC-REPO-RFT-HP-01: Tìm token đang active theo chuỗi token")
    void findByTokenAndIsRevokedFalse_Active() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("refresh@speed.vn"));
        RefreshToken saved = refreshTokenRepository.saveAndFlush(
                EntityFixtures.refreshToken(user, "active-token"));

        assertThat(refreshTokenRepository.findByTokenAndIsRevokedFalse("active-token"))
                .isPresent()
                .get()
                .extracting(RefreshToken::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-RFT-HP-02: revokeAllByUserId thu hồi toàn bộ token của user, không đụng user khác")
    void revokeAllByUserId_RevokesOnlyTargetUser() {
        User userA = entityManager.persistAndFlush(EntityFixtures.user("a@speed.vn", "0901234567"));
        User userB = entityManager.persistAndFlush(EntityFixtures.user("b@speed.vn", "0912345678"));
        RefreshToken tokenA1 = refreshTokenRepository.saveAndFlush(
                EntityFixtures.refreshToken(userA, "token-a1"));
        RefreshToken tokenA2 = refreshTokenRepository.saveAndFlush(
                EntityFixtures.refreshToken(userA, "token-a2"));
        RefreshToken tokenB = refreshTokenRepository.saveAndFlush(
                EntityFixtures.refreshToken(userB, "token-b"));

        refreshTokenRepository.revokeAllByUserId(userA.getId());
        entityManager.clear();

        assertThat(refreshTokenRepository.findById(tokenA1.getId()).orElseThrow().getIsRevoked()).isTrue();
        assertThat(refreshTokenRepository.findById(tokenA2.getId()).orElseThrow().getIsRevoked()).isTrue();
        assertThat(refreshTokenRepository.findById(tokenB.getId()).orElseThrow().getIsRevoked()).isFalse();
    }

    @Test
    @DisplayName("TC-REPO-RFT-ED-01: Token đã thu hồi không được trả về")
    void findByTokenAndIsRevokedFalse_Revoked() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("revoked@speed.vn"));
        RefreshToken token = EntityFixtures.refreshToken(user, "revoked-token");
        token.setIsRevoked(true);
        refreshTokenRepository.saveAndFlush(token);

        assertThat(refreshTokenRepository.findByTokenAndIsRevokedFalse("revoked-token")).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-RFT-ED-02: User không có token thì revokeAllByUserId không lỗi và không đổi token khác")
    void revokeAllByUserId_NoTokens_NoOp() {
        User userA = entityManager.persistAndFlush(EntityFixtures.user("empty@speed.vn", "0901234567"));
        User userB = entityManager.persistAndFlush(EntityFixtures.user("other@speed.vn", "0912345678"));
        RefreshToken tokenB = refreshTokenRepository.saveAndFlush(
                EntityFixtures.refreshToken(userB, "token-other"));

        assertThatCode(() -> refreshTokenRepository.revokeAllByUserId(userA.getId()))
                .doesNotThrowAnyException();
        entityManager.clear();

        assertThat(refreshTokenRepository.findById(tokenB.getId()).orElseThrow().getIsRevoked()).isFalse();
    }

    @Test
    @DisplayName("TC-REPO-RFT-EX-01: Chuỗi token trùng vi phạm unique constraint")
    void duplicateToken_Throws() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("duplicate-token@speed.vn"));
        refreshTokenRepository.saveAndFlush(EntityFixtures.refreshToken(user, "duplicate-token"));

        assertThatThrownBy(() -> refreshTokenRepository.saveAndFlush(
                EntityFixtures.refreshToken(user, "duplicate-token")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
