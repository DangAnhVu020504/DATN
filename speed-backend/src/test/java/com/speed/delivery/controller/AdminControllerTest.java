package com.speed.delivery.controller;

import com.speed.delivery.dto.response.DashboardResponse;
import com.speed.delivery.dto.response.LogResponse;
import com.speed.delivery.dto.response.OrderResponse;
import com.speed.delivery.dto.response.UserResponse;
import com.speed.delivery.exception.ResourceNotFoundException;
import com.speed.delivery.service.AdminService;
import com.speed.delivery.service.AuditLogService;
import com.speed.delivery.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminController Unit Tests")
class AdminControllerTest extends ControllerTestSupport {

    @Mock
    private AdminService adminService;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private OrderService orderService;

    @InjectMocks
    private AdminController adminController;

    private MockMvc mockMvc;
    private Pageable pageable;
    private UserResponse userResponse;
    private LogResponse logResponse;
    private OrderResponse orderResponse;
    private DashboardResponse dashboardResponse;

    @BeforeEach
    void setUp() {
        mockMvc = mockMvcFor(adminController);
        pageable = PageRequest.of(0, 10);
        userResponse = UserResponse.builder()
                .id(1L)
                .email(AUTH_EMAIL)
                .fullName("Nguyen Van Test")
                .phone("0901234567")
                .isActive(true)
                .isVerified(true)
                .roles(List.of("ROLE_CUSTOMER"))
                .build();
        logResponse = LogResponse.builder()
                .id(15L)
                .userId(1L)
                .action("CREATE_ORDER")
                .entityType("Order")
                .entityId(42L)
                .build();
        orderResponse = OrderResponse.builder()
                .id(42L)
                .orderCode("ORD-42")
                .customerId(1L)
                .customerName("Nguyen Van Test")
                .status("PENDING")
                .totalPrice(new BigDecimal("25000"))
                .build();
        dashboardResponse = DashboardResponse.builder()
                .totalOrders(10)
                .totalCustomers(4)
                .totalDrivers(3)
                .totalRevenue(new BigDecimal("1000000"))
                .pendingOrders(2)
                .deliveringOrders(1)
                .completedOrders(6)
                .cancelledOrders(1)
                .build();
    }

    @Test
    @DisplayName("AD-TC01: Dashboard trả 200 với thống kê")
    void getDashboard_Success() throws Exception {
        given(adminService.getDashboardStats()).willReturn(dashboardResponse);

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.totalOrders").value(10))
                .andExpect(jsonPath("$.data.pendingOrders").value(2))
                .andExpect(jsonPath("$.timestamp").exists());

        then(adminService).should().getDashboardStats();
        then(adminService).shouldHaveNoMoreInteractions();
        then(auditLogService).shouldHaveNoInteractions();
        then(orderService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AD-TC02: Danh sách người dùng trả 200 với Page đúng tham số")
    void getAllUsers_Success() throws Exception {
        given(adminService.getAllUsers(pageable))
                .willReturn(new PageImpl<>(List.of(userResponse), pageable, 1));

        mockMvc.perform(get("/admin/users").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.content[0].id").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.timestamp").exists());

        then(adminService).should().getAllUsers(PageRequest.of(0, 10));
        then(adminService).shouldHaveNoMoreInteractions();
        then(auditLogService).shouldHaveNoInteractions();
        then(orderService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AD-TC03: Chi tiết người dùng trả 200 với UserResponse")
    void getUserById_Success() throws Exception {
        given(adminService.getUserById(1L)).willReturn(userResponse);

        mockMvc.perform(get("/admin/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.timestamp").exists());

        then(adminService).should().getUserById(1L);
        then(adminService).shouldHaveNoMoreInteractions();
        then(auditLogService).shouldHaveNoInteractions();
        then(orderService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AD-TC04: Kích hoạt người dùng trả 200 với message tương ứng")
    void toggleUserActive_ActiveTrue() throws Exception {
        mockMvc.perform(put("/admin/users/1/toggle-active").param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã kích hoạt"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(adminService).should().toggleUserActive(1L, true);
        then(adminService).shouldHaveNoMoreInteractions();
        then(auditLogService).shouldHaveNoInteractions();
        then(orderService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AD-TC05: Vô hiệu hóa người dùng trả 200 với message tương ứng")
    void toggleUserActive_ActiveFalse() throws Exception {
        mockMvc.perform(put("/admin/users/1/toggle-active").param("active", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã vô hiệu hóa"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(adminService).should().toggleUserActive(1L, false);
        then(adminService).shouldHaveNoMoreInteractions();
        then(auditLogService).shouldHaveNoInteractions();
        then(orderService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AD-TC06: Xóa người dùng trả 200, không có data")
    void deleteUser_Success() throws Exception {
        mockMvc.perform(delete("/admin/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã xóa người dùng"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(adminService).should().deleteUser(1L);
        then(adminService).shouldHaveNoMoreInteractions();
        then(auditLogService).shouldHaveNoInteractions();
        then(orderService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AD-TC07: Danh sách audit log trả 200 với Page")
    void getAllLogs_Success() throws Exception {
        given(auditLogService.getAllLogs(pageable))
                .willReturn(new PageImpl<>(List.of(logResponse), pageable, 1));

        mockMvc.perform(get("/admin/logs").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(15))
                .andExpect(jsonPath("$.timestamp").exists());

        then(auditLogService).should().getAllLogs(PageRequest.of(0, 10));
        then(auditLogService).shouldHaveNoMoreInteractions();
        then(adminService).shouldHaveNoInteractions();
        then(orderService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AD-TC08: Audit log theo user trả 200 với Page")
    void getUserLogs_Success() throws Exception {
        given(auditLogService.getUserLogs(1L, pageable))
                .willReturn(new PageImpl<>(List.of(logResponse), pageable, 1));

        mockMvc.perform(get("/admin/logs/user/1").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(15))
                .andExpect(jsonPath("$.timestamp").exists());

        then(auditLogService).should().getUserLogs(1L, PageRequest.of(0, 10));
        then(auditLogService).shouldHaveNoMoreInteractions();
        then(adminService).shouldHaveNoInteractions();
        then(orderService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AD-TC09: Danh sách đơn hàng theo trạng thái trả 200 với Page")
    void getOrders_Success() throws Exception {
        given(orderService.getAllOrders("PENDING", pageable))
                .willReturn(new PageImpl<>(List.of(orderResponse), pageable, 1));

        mockMvc.perform(get("/admin/orders")
                        .param("status", "PENDING")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(42))
                .andExpect(jsonPath("$.timestamp").exists());

        then(orderService).should().getAllOrders("PENDING", PageRequest.of(0, 10));
        then(orderService).shouldHaveNoMoreInteractions();
        then(adminService).shouldHaveNoInteractions();
        then(auditLogService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AD-TC10: User không tồn tại trả 404 với message ResourceNotFoundException")
    void getUserById_NotFound() throws Exception {
        given(adminService.getUserById(99L))
                .willThrow(new ResourceNotFoundException("User", "id", 99L));

        mockMvc.perform(get("/admin/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("User không tìm thấy với id: '99'"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(adminService).should().getUserById(99L);
    }

    @Test
    @DisplayName("AD-TC11: AccessDeniedException trả 403 với message cố định")
    void getUserById_AccessDenied() throws Exception {
        given(adminService.getUserById(1L))
                .willThrow(new AccessDeniedException("Access Denied"));

        mockMvc.perform(get("/admin/users/1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Bạn không có quyền truy cập tài nguyên này"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(adminService).should().getUserById(1L);
    }

    @Test
    @DisplayName("AD-TC12: Danh sách người dùng rỗng trả 200 với Page rỗng")
    void getAllUsers_Empty() throws Exception {
        given(adminService.getAllUsers(pageable))
                .willReturn(new PageImpl<>(List.of(), pageable, 0));

        mockMvc.perform(get("/admin/users").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.timestamp").exists());

        then(adminService).should().getAllUsers(PageRequest.of(0, 10));
        then(adminService).shouldHaveNoMoreInteractions();
        then(auditLogService).shouldHaveNoInteractions();
        then(orderService).shouldHaveNoInteractions();
    }
}
