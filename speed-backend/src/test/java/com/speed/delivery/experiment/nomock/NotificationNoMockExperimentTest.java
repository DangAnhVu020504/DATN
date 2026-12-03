package com.speed.delivery.experiment.nomock;

import com.speed.delivery.dto.response.NotificationResponse;
import com.speed.delivery.entity.Notification;
import com.speed.delivery.entity.User;
import com.speed.delivery.enums.NotificationType;
import com.speed.delivery.exception.ResourceNotFoundException;
import com.speed.delivery.repository.NotificationRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.service.impl.NotificationServiceImpl;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phương án B (No-Mock) - NotificationServiceImpl với Repository thật + H2.
 * Đối chứng 1-1 với {@code NotificationServiceImplTest} (Phương án A - Mock).
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] NotificationServiceImpl - Repository thật + H2")
class NotificationNoMockExperimentTest extends AbstractNoMockExperiment {

    private static final long MISSING_ID = 9_999_999L;

    @Autowired private NotificationServiceImpl notificationService;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private UserRepository userRepository;

    private User user;

    @BeforeEach
    void seed() {
        user = userRepository.save(
                EntityFixtures.user("ntf-" + System.nanoTime() + "@speed.vn", "0903333333"));
    }

    @Test
    @DisplayName("NO-01: Gửi thông báo thành công - lưu đúng nội dung, isRead = false")
    void no01_sendNotification_success() {
        notificationService.sendNotification(
                user.getId(), "Chào mừng", "Chào mừng bạn đến Speed", "SYSTEM");

        List<Notification> saved = notificationRepository.findAll();
        assertThat(saved).hasSize(1);
        Notification notification = saved.get(0);
        assertThat(notification.getUser().getId()).isEqualTo(user.getId());
        assertThat(notification.getTitle()).isEqualTo("Chào mừng");
        assertThat(notification.getMessage()).isEqualTo("Chào mừng bạn đến Speed");
        assertThat(notification.getType()).isEqualTo(NotificationType.SYSTEM);
        assertThat(notification.getIsRead()).isFalse();
    }

    @Test
    @DisplayName("NO-02: Đánh dấu đã đọc khi thông báo không tồn tại - không ném ngoại lệ")
    void no02_markAsRead_notFound() {
        assertThatCode(() -> notificationService.markAsRead(MISSING_ID))
                .doesNotThrowAnyException();

        assertThat(notificationRepository.count()).isZero();
    }

    @Test
    @DisplayName("NO-03: Xóa thông báo không tồn tại - ResourceNotFoundException")
    void no03_deleteNotification_notFound() {
        assertThatThrownBy(() -> notificationService.deleteNotification(MISSING_ID))
                .isInstanceOf(ResourceNotFoundException.class);

        assertThat(notificationRepository.count()).isZero();
    }
}
