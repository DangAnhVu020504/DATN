package com.speed.delivery.repository;

import com.speed.delivery.entity.Notification;
import com.speed.delivery.entity.User;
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
@DisplayName("NotificationRepository JPA Tests")
class NotificationRepositoryTest {

    private static final LocalDateTime BASE_TIME = LocalDateTime.of(2026, 1, 2, 3, 4, 5);

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TC-REPO-NTF-HP-01: Thông báo của user sắp xếp mới nhất trước")
    void findByUserIdOrderByCreatedAtDesc_NewestFirst() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("notification@speed.vn"));
        Notification older = persistNotification(user, "Older", BASE_TIME, false);
        Notification newer = persistNotification(user, "Newer", BASE_TIME.plusHours(1), false);

        Page<Notification> page = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                user.getId(), PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(Notification::getId)
                .containsExactly(newer.getId(), older.getId());
    }

    @Test
    @DisplayName("TC-REPO-NTF-HP-02: Đếm đúng số thông báo chưa đọc của user")
    void countByUserIdAndIsReadFalse_Counts() {
        User user = entityManager.persistAndFlush(EntityFixtures.user("notification-count@speed.vn"));
        persistNotification(user, "Unread 1", BASE_TIME, false);
        persistNotification(user, "Unread 2", BASE_TIME.plusHours(1), false);
        persistNotification(user, "Read", BASE_TIME.plusHours(2), true);

        assertThat(notificationRepository.countByUserIdAndIsReadFalse(user.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("TC-REPO-NTF-ED-01: User không có thông báo trả Page rỗng")
    void findByUserIdOrderByCreatedAtDesc_Unknown() {
        assertThat(notificationRepository.findByUserIdOrderByCreatedAtDesc(999L, PageRequest.of(0, 10)))
                .isEmpty();
    }

    @Test
    @DisplayName("TC-REPO-NTF-ED-02: User không có thông báo chưa đọc trả 0")
    void countByUserIdAndIsReadFalse_NoRows() {
        assertThat(notificationRepository.countByUserIdAndIsReadFalse(999L)).isZero();
    }

    private Notification persistNotification(User user, String title,
                                             LocalDateTime createdAt, boolean read) {
        Notification notification = EntityFixtures.notification(user, title);
        notification.setIsRead(read);
        notification = notificationRepository.saveAndFlush(notification);
        jdbcTemplate.update("UPDATE notifications SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(createdAt), notification.getId());
        entityManager.clear();
        return notification;
    }
}
