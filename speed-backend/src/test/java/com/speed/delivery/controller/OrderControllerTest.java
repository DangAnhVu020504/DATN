package com.speed.delivery.controller;

import com.speed.delivery.dto.request.CreateOrderRequest;
import com.speed.delivery.dto.response.OrderHistoryResponse;
import com.speed.delivery.dto.response.OrderResponse;
import com.speed.delivery.dto.response.UserResponse;
import com.speed.delivery.exception.PaymentFailedException;
import com.speed.delivery.exception.ResourceNotFoundException;
import com.speed.delivery.service.AuthService;
import com.speed.delivery.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderController Unit Tests")
class OrderControllerTest extends ControllerTestSupport {

    private static final String VALID_CREATE_ORDER = """
            {"pickupAddress":"1 Nguyen Hue","pickupContactName":"Nguyen Van Test",\
            "pickupContactPhone":"0901234567","deliveryAddress":"2 Le Loi",\
            "deliveryContactName":"Tran Thi Nhan","deliveryContactPhone":"0912345678",\
            "deliveryType":"STANDARD","packageWeight":2.5,"paymentMethod":"CASH"}""";
    private static final String CREATE_ORDER_WITHOUT_PICKUP_ADDRESS = """
            {"pickupContactName":"Nguyen Van Test","pickupContactPhone":"0901234567",\
            "deliveryAddress":"2 Le Loi","deliveryContactName":"Tran Thi Nhan",\
            "deliveryContactPhone":"0912345678","deliveryType":"STANDARD",\
            "packageWeight":2.5,"paymentMethod":"CASH"}""";

    @Mock
    private OrderService orderService;

    @Mock
    private AuthService authService;

    @InjectMocks
    private OrderController orderController;

    private MockMvc mockMvc;
    private Pageable pageable;
    private OrderResponse orderResponse;
    private UserResponse userResponse;
    private OrderHistoryResponse orderHistoryResponse;

    @BeforeEach
    void setUp() {
        mockMvc = mockMvcFor(orderController);
        pageable = PageRequest.of(0, 10);
        orderResponse = OrderResponse.builder()
                .id(42L)
                .orderCode("ORD-42")
                .customerId(1L)
                .customerName("Nguyen Van Test")
                .status("PENDING")
                .totalPrice(new BigDecimal("25000"))
                .build();
        userResponse = UserResponse.builder()
                .id(1L)
                .email(AUTH_EMAIL)
                .fullName("Nguyen Van Test")
                .phone("0901234567")
                .isActive(true)
                .isVerified(true)
                .roles(List.of("ROLE_CUSTOMER"))
                .build();
        orderHistoryResponse = OrderHistoryResponse.builder()
                .id(1L)
                .status("PENDING")
                .note("Created")
                .changedBy(1L)
                .build();
    }

    @Test
    @DisplayName("OR-TC01: Tạo đơn hàng trả 201 và delegate CreateOrderRequest")
    void createOrder_Success() throws Exception {
        given(orderService.createOrder(eq(AUTH_EMAIL), any(CreateOrderRequest.class)))
                .willReturn(orderResponse);

        mockMvc.perform(post("/orders")
                        .principal(authentication())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CREATE_ORDER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Tạo đơn hàng thành công"))
                .andExpect(jsonPath("$.data.id").value(42))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<CreateOrderRequest> captor = ArgumentCaptor.forClass(CreateOrderRequest.class);
        then(orderService).should().createOrder(eq(AUTH_EMAIL), captor.capture());
        then(orderService).shouldHaveNoMoreInteractions();
        then(authService).shouldHaveNoInteractions();

        assertThat(captor.getValue().getPickupAddress()).isEqualTo("1 Nguyen Hue");
        assertThat(captor.getValue().getDeliveryAddress()).isEqualTo("2 Le Loi");
        assertThat(captor.getValue().getDeliveryType()).isEqualTo("STANDARD");
        assertThat(captor.getValue().getPackageWeight()).isEqualByComparingTo("2.5");
        assertThat(captor.getValue().getPaymentMethod()).isEqualTo("CASH");
    }

    @Test
    @DisplayName("OR-TC02: Lấy đơn hàng theo id trả 200 với OrderResponse")
    void getOrderById_Success() throws Exception {
        given(orderService.getOrderById(42L)).willReturn(orderResponse);

        mockMvc.perform(get("/orders/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(42))
                .andExpect(jsonPath("$.data.orderCode").value("ORD-42"))
                .andExpect(jsonPath("$.timestamp").exists());

        then(orderService).should().getOrderById(42L);
        then(orderService).shouldHaveNoMoreInteractions();
        then(authService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("OR-TC03: Lịch sử trạng thái đơn hàng trả 200 với dữ liệu")
    void getOrderHistory_Success() throws Exception {
        given(orderService.getOrderHistory(42L)).willReturn(List.of(orderHistoryResponse));

        mockMvc.perform(get("/orders/42/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].status").value("PENDING"))
                .andExpect(jsonPath("$.data[0].changedBy").value(1))
                .andExpect(jsonPath("$.timestamp").exists());

        then(orderService).should().getOrderHistory(42L);
        then(orderService).shouldHaveNoMoreInteractions();
        then(authService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("OR-TC04: Lấy đơn hàng theo mã trả 200 với OrderResponse")
    void getOrderByCode_Success() throws Exception {
        given(orderService.getOrderByCode("ORD-42")).willReturn(orderResponse);

        mockMvc.perform(get("/orders/code/ORD-42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderCode").value("ORD-42"))
                .andExpect(jsonPath("$.timestamp").exists());

        then(orderService).should().getOrderByCode("ORD-42");
        then(orderService).shouldHaveNoMoreInteractions();
        then(authService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("OR-TC05: Đơn hàng của khách trả 200 với Page đúng tham số")
    void getCustomerOrders_Success() throws Exception {
        given(orderService.getCustomerOrders(1L, pageable))
                .willReturn(new PageImpl<>(List.of(orderResponse), pageable, 1));

        mockMvc.perform(get("/orders/customer/1").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(42))
                .andExpect(jsonPath("$.timestamp").exists());

        then(orderService).should().getCustomerOrders(1L, PageRequest.of(0, 10));
        then(orderService).shouldHaveNoMoreInteractions();
        then(authService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("OR-TC06: Cập nhật trạng thái lấy changedBy từ profile trước khi gọi service")
    void updateStatus_Success() throws Exception {
        OrderResponse confirmedOrder = OrderResponse.builder()
                .id(42L)
                .orderCode("ORD-42")
                .status("CONFIRMED")
                .build();
        given(authService.getProfile(AUTH_EMAIL)).willReturn(userResponse);
        given(orderService.updateOrderStatus(42L, "CONFIRMED", 1L)).willReturn(confirmedOrder);

        mockMvc.perform(put("/orders/42/status")
                        .param("status", "CONFIRMED")
                        .principal(authentication()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.timestamp").exists());

        InOrder inOrder = Mockito.inOrder(authService, orderService);
        inOrder.verify(authService).getProfile(AUTH_EMAIL);
        inOrder.verify(orderService).updateOrderStatus(42L, "CONFIRMED", 1L);
        then(authService).shouldHaveNoMoreInteractions();
        then(orderService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("OR-TC07: Hủy đơn lấy cancelledBy từ profile trước khi gọi service")
    void cancelOrder_Success() throws Exception {
        OrderResponse cancelledOrder = OrderResponse.builder()
                .id(42L)
                .orderCode("ORD-42")
                .status("CANCELLED")
                .build();
        given(authService.getProfile(AUTH_EMAIL)).willReturn(userResponse);
        given(orderService.cancelOrder(42L, "changed mind", 1L)).willReturn(cancelledOrder);

        mockMvc.perform(put("/orders/42/cancel")
                        .param("reason", "changed mind")
                        .principal(authentication()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.timestamp").exists());

        InOrder inOrder = Mockito.inOrder(authService, orderService);
        inOrder.verify(authService).getProfile(AUTH_EMAIL);
        inOrder.verify(orderService).cancelOrder(42L, "changed mind", 1L);
        then(authService).shouldHaveNoMoreInteractions();
        then(orderService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("OR-TC08: Thiếu địa chỉ lấy hàng trả 400 và không gọi service nào")
    void createOrder_MissingPickupAddress() throws Exception {
        mockMvc.perform(post("/orders")
                        .principal(authentication())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_ORDER_WITHOUT_PICKUP_ADDRESS))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.errors.pickupAddress").value("Địa chỉ lấy hàng không được để trống"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(orderService).shouldHaveNoInteractions();
        then(authService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("OR-TC09: Danh sách đơn hàng rỗng trả 200 với Page rỗng")
    void getCustomerOrders_Empty() throws Exception {
        given(orderService.getCustomerOrders(1L, pageable))
                .willReturn(new PageImpl<>(List.of(), pageable, 0));

        mockMvc.perform(get("/orders/customer/1").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.timestamp").exists());

        then(orderService).should().getCustomerOrders(1L, PageRequest.of(0, 10));
        then(orderService).shouldHaveNoMoreInteractions();
        then(authService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("OR-TC10: Thanh toán thất bại trả 402 với message PaymentFailedException")
    void createOrder_PaymentFailed() throws Exception {
        given(orderService.createOrder(eq(AUTH_EMAIL), any(CreateOrderRequest.class)))
                .willThrow(new PaymentFailedException("Số tiền thanh toán không hợp lệ"));

        mockMvc.perform(post("/orders")
                        .principal(authentication())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CREATE_ORDER))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Số tiền thanh toán không hợp lệ"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<CreateOrderRequest> captor = ArgumentCaptor.forClass(CreateOrderRequest.class);
        then(orderService).should().createOrder(eq(AUTH_EMAIL), captor.capture());
        assertThat(captor.getValue().getPickupAddress()).isEqualTo("1 Nguyen Hue");
        then(authService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("OR-TC11: Profile lỗi trả 404 và không gọi orderService")
    void updateStatus_ProfileNotFound() throws Exception {
        given(authService.getProfile(AUTH_EMAIL))
                .willThrow(new ResourceNotFoundException("User not found"));

        mockMvc.perform(put("/orders/42/status")
                        .param("status", "CONFIRMED")
                        .principal(authentication()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("User not found"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(authService).should().getProfile(AUTH_EMAIL);
        then(authService).shouldHaveNoMoreInteractions();
        then(orderService).shouldHaveNoInteractions();
    }
}
