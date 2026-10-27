package com.speed.delivery.controller;

import com.speed.delivery.dto.response.NotificationResponse;
import com.speed.delivery.exception.ResourceNotFoundException;
import com.speed.delivery.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationController Unit Tests")
class NotificationControllerTest extends ControllerTestSupport {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationController notificationController;

    private MockMvc mockMvc;
    private Pageable pageable;
    private NotificationResponse notificationResponse;

    @BeforeEach
    void setUp() {
        mockMvc = mockMvcFor(notificationController);
        pageable = PageRequest.of(0, 10);
        notificationResponse = NotificationResponse.builder()
                .id(13L)
                .title("Hello")
                .message("World")
                .type("ORDER")
                .isRead(false)
                .build();
    }

    @Test
    @DisplayName("NO-TC01: Danh sách thông báo trả 200 với Pageable đúng tham số")
    void getUserNotifications_Success() throws Exception {
        given(notificationService.getUserNotifications(1L, pageable))
                .willReturn(List.of(notificationResponse));

        mockMvc.perform(get("/notifications/user/1").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data[0].id").value(13))
                .andExpect(jsonPath("$.timestamp").exists());

        then(notificationService).should().getUserNotifications(1L, PageRequest.of(0, 10));
        then(notificationService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("NO-TC02: Đánh dấu đã đọc trả 200, không có data")
    void markAsRead_Success() throws Exception {
        mockMvc.perform(put("/notifications/13/read"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã đánh dấu đã đọc"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(notificationService).should().markAsRead(13L);
        then(notificationService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("NO-TC03: Xóa thông báo trả 200, không có data")
    void deleteNotification_Success() throws Exception {
        mockMvc.perform(delete("/notifications/13"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã xóa thông báo"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(notificationService).should().deleteNotification(13L);
        then(notificationService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("NO-TC04: Số thông báo chưa đọc trả 200 với số đếm")
    void getUnreadCount_Success() throws Exception {
        given(notificationService.getUnreadCount(1L)).willReturn(3L);

        mockMvc.perform(get("/notifications/user/1/unread-count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data").value(3))
                .andExpect(jsonPath("$.timestamp").exists());

        then(notificationService).should().getUnreadCount(1L);
        then(notificationService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("NO-TC05: Gửi thông báo trả 200, không có data")
    void sendNotification_Success() throws Exception {
        mockMvc.perform(post("/notifications")
                        .param("userId", "1")
                        .param("title", "Hello")
                        .param("message", "World")
                        .param("type", "ORDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã gửi thông báo"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(notificationService).should().sendNotification(1L, "Hello", "World", "ORDER");
        then(notificationService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("NO-TC06: Gửi thông báo đơn hàng trả 200, không có data")
    void sendOrderNotification_Success() throws Exception {
        mockMvc.perform(post("/notifications/order")
                        .param("userId", "1")
                        .param("orderId", "42")
                        .param("title", "Update")
                        .param("message", "Delivered"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã gửi thông báo đơn hàng"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(notificationService).should().sendOrderNotification(1L, 42L, "Update", "Delivered");
        then(notificationService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("NO-TC07: Notification không tồn tại trả 404 với message ResourceNotFoundException")
    void markAsRead_NotFound() throws Exception {
        willThrow(new ResourceNotFoundException("Notification", "id", 99L))
                .given(notificationService).markAsRead(99L);

        mockMvc.perform(put("/notifications/99/read"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Notification không tìm thấy với id: '99'"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(notificationService).should().markAsRead(99L);
    }

    @Test
    @DisplayName("NO-TC08: Số thông báo chưa đọc bằng 0 trả 200 với data 0")
    void getUnreadCount_Zero() throws Exception {
        given(notificationService.getUnreadCount(1L)).willReturn(0L);

        mockMvc.perform(get("/notifications/user/1/unread-count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data").value(0))
                .andExpect(jsonPath("$.timestamp").exists());

        then(notificationService).should().getUnreadCount(1L);
        then(notificationService).shouldHaveNoMoreInteractions();
    }
}
