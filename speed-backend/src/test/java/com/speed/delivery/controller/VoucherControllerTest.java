package com.speed.delivery.controller;

import com.speed.delivery.dto.request.VoucherRequest;
import com.speed.delivery.entity.Voucher;
import com.speed.delivery.enums.DiscountType;
import com.speed.delivery.exception.VoucherExpiredException;
import com.speed.delivery.service.VoucherService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("VoucherController Unit Tests")
class VoucherControllerTest extends ControllerTestSupport {

    @Mock
    private VoucherService voucherService;

    @InjectMocks
    private VoucherController voucherController;

    private MockMvc mockMvc;
    private Voucher voucher;

    @BeforeEach
    void setUp() {
        mockMvc = mockMvcFor(voucherController);
        voucher = Voucher.builder()
                .id(5L)
                .code("SPEED10")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10"))
                .minOrderValue(new BigDecimal("100000"))
                .usageLimit(100)
                .isActive(true)
                .startDate(LocalDateTime.of(2026, 1, 1, 0, 0, 0))
                .endDate(LocalDateTime.of(2026, 12, 31, 23, 59, 59))
                .build();
    }

    @Test
    @DisplayName("VO-TC01: Voucher active trả 200 và map entity sang VoucherResponse")
    void getActiveVouchers_Success() throws Exception {
        given(voucherService.getActiveVouchers()).willReturn(List.of(voucher));

        mockMvc.perform(get("/vouchers/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data[0].id").value(5))
                .andExpect(jsonPath("$.data[0].code").value("SPEED10"))
                .andExpect(jsonPath("$.data[0].discountType").value("PERCENTAGE"))
                .andExpect(jsonPath("$.data[0].isActive").value(true))
                .andExpect(jsonPath("$.timestamp").exists());

        then(voucherService).should().getActiveVouchers();
        then(voucherService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("VO-TC02: Tất cả voucher trả 200 và map entity sang VoucherResponse")
    void getAllVouchers_Success() throws Exception {
        given(voucherService.getAllVouchers()).willReturn(List.of(voucher));

        mockMvc.perform(get("/vouchers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(5))
                .andExpect(jsonPath("$.timestamp").exists());

        then(voucherService).should().getAllVouchers();
        then(voucherService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("VO-TC03: Toggle voucher trả 200 với trạng thái mới")
    void toggleActive_Success() throws Exception {
        Voucher toggledVoucher = Voucher.builder()
                .id(5L)
                .code("SPEED10")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10"))
                .minOrderValue(new BigDecimal("100000"))
                .usageLimit(100)
                .isActive(false)
                .build();
        given(voucherService.toggleActive(5L)).willReturn(toggledVoucher);

        mockMvc.perform(put("/vouchers/5/toggle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đã cập nhật trạng thái voucher"))
                .andExpect(jsonPath("$.data.isActive").value(false))
                .andExpect(jsonPath("$.timestamp").exists());

        then(voucherService).should().toggleActive(5L);
        then(voucherService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("VO-TC04: Chi tiết voucher trả 200 với VoucherResponse")
    void getVoucherById_Success() throws Exception {
        given(voucherService.getVoucherById(5L)).willReturn(voucher);

        mockMvc.perform(get("/vouchers/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.code").value("SPEED10"))
                .andExpect(jsonPath("$.timestamp").exists());

        then(voucherService).should().getVoucherById(5L);
        then(voucherService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("VO-TC05: Validate voucher trả 200 với message hợp lệ")
    void validateVoucher_Success() throws Exception {
        given(voucherService.validateVoucher("SPEED10", new BigDecimal("100000"))).willReturn(voucher);

        mockMvc.perform(post("/vouchers/validate")
                        .param("code", "SPEED10")
                        .param("orderValue", "100000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Voucher hợp lệ"))
                .andExpect(jsonPath("$.data.code").value("SPEED10"))
                .andExpect(jsonPath("$.timestamp").exists());

        then(voucherService).should().validateVoucher("SPEED10", new BigDecimal("100000"));
        then(voucherService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("VO-TC06: Tạo voucher trả 201 và map đầy đủ VoucherRequest")
    void createVoucher_Success() throws Exception {
        given(voucherService.createVoucher(any(Voucher.class))).willReturn(voucher);

        mockMvc.perform(post("/vouchers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(voucherRequest().build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Tạo voucher thành công"))
                .andExpect(jsonPath("$.data.id").value(5))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<Voucher> captor = ArgumentCaptor.forClass(Voucher.class);
        then(voucherService).should().createVoucher(captor.capture());
        then(voucherService).shouldHaveNoMoreInteractions();

        Voucher captured = captor.getValue();
        assertThat(captured.getCode()).isEqualTo("SPEED10");
        assertThat(captured.getDescription()).isEqualTo("Giam 10%");
        assertThat(captured.getDiscountType()).isEqualTo(DiscountType.PERCENTAGE);
        assertThat(captured.getDiscountValue()).isEqualByComparingTo("10");
        assertThat(captured.getMaxDiscount()).isEqualByComparingTo("50000");
        assertThat(captured.getMinOrderValue()).isEqualByComparingTo("100000");
        assertThat(captured.getUsageLimit()).isEqualTo(100);
        assertThat(captured.getUsedCount()).isZero();
        assertThat(captured.getIsActive()).isTrue();
        assertThat(captured.getStartDate()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0, 0));
        assertThat(captured.getEndDate()).isEqualTo(LocalDateTime.of(2026, 12, 31, 23, 59, 59));
    }

    @Test
    @DisplayName("VO-TC07: Tạo voucher không truyền minOrderValue/usageLimit dùng default")
    void createVoucher_DefaultsApplied() throws Exception {
        given(voucherService.createVoucher(any(Voucher.class))).willReturn(voucher);

        mockMvc.perform(post("/vouchers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(voucherRequest().minOrderValue(null).usageLimit(null).build())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(5))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<Voucher> captor = ArgumentCaptor.forClass(Voucher.class);
        then(voucherService).should().createVoucher(captor.capture());
        then(voucherService).shouldHaveNoMoreInteractions();

        Voucher captured = captor.getValue();
        assertThat(captured.getDiscountType()).isEqualTo(DiscountType.PERCENTAGE);
        assertThat(captured.getMinOrderValue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(captured.getUsageLimit()).isEqualTo(100);
        assertThat(captured.getUsedCount()).isZero();
        assertThat(captured.getIsActive()).isTrue();
    }

    @Test
    @DisplayName("VO-TC08: Thiếu discountValue trả 400 và không gọi service")
    void createVoucher_MissingDiscountValue() throws Exception {
        mockMvc.perform(post("/vouchers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(voucherRequest().discountValue(null).build())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.errors.discountValue").value("Giá trị giảm không được để trống"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(voucherService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("VO-TC09: Voucher hết hạn trả 400 với message VoucherExpiredException")
    void validateVoucher_Expired() throws Exception {
        given(voucherService.validateVoucher("EXPIRED", new BigDecimal("100000")))
                .willThrow(new VoucherExpiredException("Voucher đã hết hạn"));

        mockMvc.perform(post("/vouchers/validate")
                        .param("code", "EXPIRED")
                        .param("orderValue", "100000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Voucher đã hết hạn"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(voucherService).should().validateVoucher("EXPIRED", new BigDecimal("100000"));
    }

    @Test
    @DisplayName("VO-TC10: Danh sách voucher active rỗng trả 200 với mảng rỗng")
    void getActiveVouchers_Empty() throws Exception {
        given(voucherService.getActiveVouchers()).willReturn(List.of());

        mockMvc.perform(get("/vouchers/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.timestamp").exists());

        then(voucherService).should().getActiveVouchers();
        then(voucherService).shouldHaveNoMoreInteractions();
    }

    private VoucherRequest.VoucherRequestBuilder voucherRequest() {
        return VoucherRequest.builder()
                .code("SPEED10")
                .description("Giam 10%")
                .discountType("PERCENTAGE")
                .discountValue(new BigDecimal("10"))
                .maxDiscount(new BigDecimal("50000"))
                .minOrderValue(new BigDecimal("100000"))
                .usageLimit(100)
                .startDate(LocalDateTime.of(2026, 1, 1, 0, 0, 0))
                .endDate(LocalDateTime.of(2026, 12, 31, 23, 59, 59));
    }
}
