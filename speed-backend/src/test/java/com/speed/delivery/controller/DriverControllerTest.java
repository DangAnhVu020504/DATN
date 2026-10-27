package com.speed.delivery.controller;

import com.speed.delivery.dto.response.DriverResponse;
import com.speed.delivery.dto.response.OrderResponse;
import com.speed.delivery.exception.ResourceNotFoundException;
import com.speed.delivery.service.DriverService;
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
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("DriverController Unit Tests")
class DriverControllerTest extends ControllerTestSupport {

    @Mock
    private DriverService driverService;

    @InjectMocks
    private DriverController driverController;

    private MockMvc mockMvc;
    private Pageable pageable;
    private OrderResponse orderResponse;
    private DriverResponse driverResponse;

    @BeforeEach
    void setUp() {
        mockMvc = mockMvcFor(driverController);
        pageable = PageRequest.of(0, 10);
        orderResponse = OrderResponse.builder()
                .id(42L)
                .orderCode("ORD-42")
                .customerId(1L)
                .customerName("Nguyen Van Test")
                .status("PENDING")
                .totalPrice(new BigDecimal("25000"))
                .build();
        driverResponse = DriverResponse.builder()
                .id(3L)
                .userId(4L)
                .fullName("Tran Van Driver")
                .status("AVAILABLE")
                .isAvailable(true)
                .totalEarnings(new BigDecimal("150000"))
                .build();
    }

    @Test
    @DisplayName("DR-TC01: Bật nhận đơn trả 200 với message tương ứng")
    void toggleAvailability_AvailableTrue() throws Exception {
        mockMvc.perform(put("/drivers/3/availability").param("available", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã bật nhận đơn"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().toggleAvailability(3L, true);
        then(driverService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("DR-TC02: Tắt nhận đơn trả 200 với message tương ứng")
    void toggleAvailability_AvailableFalse() throws Exception {
        mockMvc.perform(put("/drivers/3/availability").param("available", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã tắt nhận đơn"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().toggleAvailability(3L, false);
        then(driverService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("DR-TC03: Nhận đơn trả 200 với OrderResponse")
    void acceptOrder_Success() throws Exception {
        given(driverService.acceptOrder(3L, 42L)).willReturn(orderResponse);

        mockMvc.perform(post("/drivers/3/orders/42/accept"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Nhận đơn thành công"))
                .andExpect(jsonPath("$.data.id").value(42))
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().acceptOrder(3L, 42L);
        then(driverService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("DR-TC04: Từ chối đơn trả 200, không có data")
    void rejectOrder_Success() throws Exception {
        mockMvc.perform(post("/drivers/3/orders/42/reject"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã từ chối đơn hàng"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().rejectOrder(3L, 42L);
        then(driverService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("DR-TC05: Hoàn thành giao hàng trả 200 với OrderResponse")
    void completeDelivery_Success() throws Exception {
        given(driverService.completeDelivery(3L, 42L)).willReturn(orderResponse);

        mockMvc.perform(put("/drivers/3/orders/42/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Giao hàng thành công"))
                .andExpect(jsonPath("$.data.id").value(42))
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().completeDelivery(3L, 42L);
        then(driverService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("DR-TC06: Lịch sử giao hàng trả 200 với Page đúng tham số")
    void getDeliveryHistory_Success() throws Exception {
        given(driverService.getDeliveryHistory(3L, pageable))
                .willReturn(new PageImpl<>(List.of(orderResponse), pageable, 1));

        mockMvc.perform(get("/drivers/3/orders").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.content[0].id").value(42))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().getDeliveryHistory(3L, PageRequest.of(0, 10));
        then(driverService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("DR-TC07: Danh sách đơn khả dụng trả 200 với dữ liệu")
    void getAvailableOrders_Success() throws Exception {
        given(driverService.getAvailableOrders(3L)).willReturn(List.of(orderResponse));

        mockMvc.perform(get("/drivers/3/available-orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(42))
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().getAvailableOrders(3L);
        then(driverService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("DR-TC08: Thu nhập tài xế trả 200 với BigDecimal")
    void getEarnings_Success() throws Exception {
        given(driverService.getEarnings(3L)).willReturn(new BigDecimal("150000"));

        mockMvc.perform(get("/drivers/3/earnings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(150000))
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().getEarnings(3L);
        then(driverService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("DR-TC09: Hồ sơ tài xế trả 200 với DriverResponse")
    void getDriverProfile_Success() throws Exception {
        given(driverService.getDriverProfile(3L)).willReturn(driverResponse);

        mockMvc.perform(get("/drivers/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(3))
                .andExpect(jsonPath("$.data.fullName").value("Tran Van Driver"))
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().getDriverProfile(3L);
        then(driverService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("DR-TC10: Driver không tồn tại trả 404 với message ResourceNotFoundException")
    void getDriverProfile_NotFound() throws Exception {
        given(driverService.getDriverProfile(99L))
                .willThrow(new ResourceNotFoundException("Driver", "id", 99L));

        mockMvc.perform(get("/drivers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Driver không tìm thấy với id: '99'"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().getDriverProfile(99L);
    }

    @Test
    @DisplayName("DR-TC11: Lịch sử giao hàng rỗng trả 200 với Page rỗng")
    void getDeliveryHistory_Empty() throws Exception {
        given(driverService.getDeliveryHistory(1L, pageable))
                .willReturn(new PageImpl<>(List.of(), pageable, 0));

        mockMvc.perform(get("/drivers/1/orders").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.timestamp").exists());

        then(driverService).should().getDeliveryHistory(1L, PageRequest.of(0, 10));
        then(driverService).shouldHaveNoMoreInteractions();
    }
}
