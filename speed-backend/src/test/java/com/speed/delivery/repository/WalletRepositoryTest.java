package com.speed.delivery.repository;

import com.speed.delivery.entity.Driver;
import com.speed.delivery.entity.User;
import com.speed.delivery.entity.Wallet;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("WalletRepository JPA Tests")
class WalletRepositoryTest {

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("TC-REPO-WAL-HP-01: Tìm ví theo driver id trả đúng bản ghi")
    void findByDriverId_Found() {
        Driver driver = persistDriver("wallet@speed.vn");
        Wallet saved = walletRepository.saveAndFlush(EntityFixtures.wallet(driver));

        assertThat(walletRepository.findByDriverId(driver.getId()))
                .isPresent()
                .get()
                .extracting(Wallet::getId)
                .isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("TC-REPO-WAL-ED-01: Driver chưa có ví trả Optional rỗng")
    void findByDriverId_Unknown() {
        assertThat(walletRepository.findByDriverId(999L)).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-WAL-EX-01: Hai ví cùng driver vi phạm unique constraint")
    void duplicateDriver_Throws() {
        Driver driver = persistDriver("duplicate-wallet@speed.vn");
        walletRepository.saveAndFlush(EntityFixtures.wallet(driver));

        assertThatThrownBy(() -> walletRepository.saveAndFlush(EntityFixtures.wallet(driver)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Driver persistDriver(String email) {
        User user = entityManager.persistAndFlush(EntityFixtures.user(email));
        return entityManager.persistAndFlush(EntityFixtures.driver(user));
    }
}
