package com.speed.delivery.controller;

import com.speed.delivery.dto.response.TransactionResponse;
import com.speed.delivery.dto.response.WalletResponse;
import com.speed.delivery.exception.BadRequestException;
import com.speed.delivery.service.WalletService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("WalletController Unit Tests")
class WalletControllerTest extends ControllerTestSupport {

    @Mock
    private WalletService walletService;

    @InjectMocks
    private WalletController walletController;

    private MockMvc mockMvc;
    private Pageable pageable;
    private WalletResponse walletResponse;
    private TransactionResponse transactionResponse;

    @BeforeEach
    void setUp() {
        mockMvc = mockMvcFor(walletController);
        pageable = PageRequest.of(0, 10);
        walletResponse = WalletResponse.builder()
                .id(9L)
                .driverId(3L)
                .balance(new BigDecimal("100000"))
                .build();
        transactionResponse = TransactionResponse.builder()
                .id(20L)
                .type("WITHDRAWAL")
                .amount(new BigDecimal("50000"))
                .balanceAfter(new BigDecimal("50000"))
                .build();
    }

    @Test
    @DisplayName("WA-TC01: Xem ví tài xế trả 200 với số dư")
    void getWallet_Success() throws Exception {
        given(walletService.getWallet(3L)).willReturn(walletResponse);

        mockMvc.perform(get("/wallets/driver/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.balance").value(100000))
                .andExpect(jsonPath("$.timestamp").exists());

        then(walletService).should().getWallet(3L);
        then(walletService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("WA-TC02: Lịch sử giao dịch trả 200 với Page đúng tham số")
    void getTransactions_Success() throws Exception {
        given(walletService.getTransactions(3L, pageable))
                .willReturn(new PageImpl<>(List.of(transactionResponse), pageable, 1));

        mockMvc.perform(get("/wallets/driver/3/transactions")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.content[0].id").value(20))
                .andExpect(jsonPath("$.timestamp").exists());

        then(walletService).should().getTransactions(3L, PageRequest.of(0, 10));
        then(walletService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("WA-TC03: Rút tiền trả 200 với số dư mới")
    void withdraw_Success() throws Exception {
        WalletResponse updatedWallet = WalletResponse.builder()
                .id(9L)
                .driverId(3L)
                .balance(new BigDecimal("50000"))
                .build();
        given(walletService.withdraw(3L, new BigDecimal("50000"))).willReturn(updatedWallet);

        mockMvc.perform(post("/wallets/driver/3/withdraw").param("amount", "50000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Rút tiền thành công"))
                .andExpect(jsonPath("$.data.balance").value(50000))
                .andExpect(jsonPath("$.timestamp").exists());

        then(walletService).should().withdraw(3L, new BigDecimal("50000"));
        then(walletService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("WA-TC04: Số dư không đủ trả 400 với message BadRequestException")
    void withdraw_InsufficientBalance() throws Exception {
        given(walletService.withdraw(3L, new BigDecimal("99999999")))
                .willThrow(new BadRequestException("Số dư không đủ. Số dư hiện tại: 100000"));

        mockMvc.perform(post("/wallets/driver/3/withdraw").param("amount", "99999999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Số dư không đủ. Số dư hiện tại: 100000"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(walletService).should().withdraw(3L, new BigDecimal("99999999"));
    }

    @Test
    @DisplayName("WA-TC05: Lịch sử giao dịch rỗng trả 200 với Page rỗng")
    void getTransactions_Empty() throws Exception {
        given(walletService.getTransactions(3L, pageable))
                .willReturn(new PageImpl<>(List.of(), pageable, 0));

        mockMvc.perform(get("/wallets/driver/3/transactions")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0))
                .andExpect(jsonPath("$.timestamp").exists());

        then(walletService).should().getTransactions(3L, PageRequest.of(0, 10));
        then(walletService).shouldHaveNoMoreInteractions();
    }
}
