package com.speed.delivery.repository;

import com.speed.delivery.entity.Log;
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
@DisplayName("LogRepository JPA Tests")
class LogRepositoryTest {

    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 1, 2, 3, 4, 5);

    @Autowired
    private LogRepository logRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TC-REPO-LOG-HP-01: Tất cả log sắp xếp mới nhất trước")
    void findAllByOrderByCreatedAtDesc_NewestFirst() {
        Log older = persistLog(1L, "CREATE", BASE_TIME);
        Log newer = persistLog(2L, "UPDATE", BASE_TIME.plusHours(1));

        Page<Log> page = logRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(Log::getId)
                .containsExactly(newer.getId(), older.getId());
    }

    @Test
    @DisplayName("TC-REPO-LOG-HP-02: Log theo user sắp xếp mới nhất trước")
    void findByUserIdOrderByCreatedAtDesc_NewestFirst() {
        Log older = persistLog(1L, "CREATE", BASE_TIME);
        Log newer = persistLog(1L, "UPDATE", BASE_TIME.plusHours(1));
        persistLog(2L, "DELETE", BASE_TIME.plusHours(2));

        Page<Log> page = logRepository.findByUserIdOrderByCreatedAtDesc(1L, PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(Log::getId)
                .containsExactly(newer.getId(), older.getId());
    }

    @Test
    @DisplayName("TC-REPO-LOG-ED-01: Chưa có log trả Page rỗng")
    void findAllByOrderByCreatedAtDesc_Empty() {
        assertThat(logRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 10))).isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-LOG-ED-02: User không có log trả Page rỗng")
    void findByUserIdOrderByCreatedAtDesc_Unknown() {
        assertThat(logRepository.findByUserIdOrderByCreatedAtDesc(999L, PageRequest.of(0, 10)))
                .isEmpty();
    }

    private Log persistLog(Long userId, String action, LocalDateTime createdAt) {
        Log log = EntityFixtures.log(action);
        log.setUserId(userId);
        log = logRepository.saveAndFlush(log);
        jdbcTemplate.update("UPDATE logs SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(createdAt), log.getId());
        entityManager.clear();
        return log;
    }
}
