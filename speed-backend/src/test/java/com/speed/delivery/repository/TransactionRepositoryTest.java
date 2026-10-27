package com.speed.delivery.repository;

import com.speed.delivery.entity.Driver;
import com.speed.delivery.entity.Transaction;
import com.speed.delivery.entity.User;
import com.speed.delivery.entity.Wallet;
import com.speed.delivery.enums.TransactionType;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@DisplayName("TransactionRepository JPA Tests")
class TransactionRepositoryTest {

    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 1, 2, 3, 4, 5);

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TC-REPO-TXN-HP-01: Giao dịch mới nhất đứng trước và phân trang đúng")
    void findByWalletIdOrderByCreatedAtDesc_NewestFirst() {
        Wallet wallet = persistWallet("txn@speed.vn");
        Transaction oldest = transactionRepository.saveAndFlush(
                EntityFixtures.transaction(wallet, TransactionType.EARNING));
        Transaction newest = transactionRepository.saveAndFlush(
                EntityFixtures.transaction(wallet, TransactionType.WITHDRAWAL));
        Transaction middle = transactionRepository.saveAndFlush(
                EntityFixtures.transaction(wallet, TransactionType.BONUS));
        updateCreatedAt("transactions", oldest.getId(), BASE_TIME);
        updateCreatedAt("transactions", newest.getId(), BASE_TIME.plusHours(2));
        updateCreatedAt("transactions", middle.getId(), BASE_TIME.plusHours(1));

        Page<Transaction> page = transactionRepository.findByWalletIdOrderByCreatedAtDesc(
                wallet.getId(), PageRequest.of(0, 2));

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent())
                .extracting(Transaction::getId)
                .containsExactly(newest.getId(), middle.getId());
    }

    @Test
    @DisplayName("TC-REPO-TXN-ED-01: Ví không tồn tại trả Page rỗng")
    void findByWalletIdOrderByCreatedAtDesc_Unknown() {
        Page<Transaction> page = transactionRepository.findByWalletIdOrderByCreatedAtDesc(
                999L, PageRequest.of(0, 10));

        assertThat(page).isEmpty();
    }

    private Wallet persistWallet(String email) {
        User user = entityManager.persistAndFlush(EntityFixtures.user(email));
        Driver driver = entityManager.persistAndFlush(EntityFixtures.driver(user));
        return entityManager.persistAndFlush(EntityFixtures.wallet(driver));
    }

    private void updateCreatedAt(String table, Long id, LocalDateTime createdAt) {
        jdbcTemplate.update("UPDATE " + table + " SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(createdAt), id);
        entityManager.clear();
    }
}
