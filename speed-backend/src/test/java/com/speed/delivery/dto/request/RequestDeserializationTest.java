package com.speed.delivery.dto.request;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.speed.delivery.support.TestObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Request DTO deserialization tests")
class RequestDeserializationTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = TestObjectMapper.create();
    }

    @Test
    @DisplayName("TC-DTO-DES-COR-HP-01: CreateOrderRequest parse scheduledTime ISO và packageWeight")
    void createOrder_ParsesIsoDateAndDecimal() throws Exception {
        String json = """
                {
                  "pickupAddress": "1 Nguyen Trai",
                  "pickupContactName": "Nguyen Van A",
                  "pickupContactPhone": "0901234567",
                  "deliveryAddress": "2 Le Loi",
                  "deliveryContactName": "Tran Thi B",
                  "deliveryContactPhone": "0907654321",
                  "deliveryType": "INSTANT",
                  "scheduledTime": "2026-01-02T03:04:05",
                  "packageWeight": 2.5
                }
                """;

        CreateOrderRequest request = objectMapper.readValue(json, CreateOrderRequest.class);

        assertThat(request.getScheduledTime()).isEqualTo(LocalDateTime.of(2026, 1, 2, 3, 4, 5));
        assertThat(request.getPackageWeight()).isEqualByComparingTo(new BigDecimal("2.5"));
        assertThat(request.getDeliveryType()).isEqualTo("INSTANT");
    }

    @Test
    @DisplayName("TC-DTO-DES-VCH-HP-01: VoucherRequest parse startDate/endDate ISO")
    void voucher_ParsesIsoDates() throws Exception {
        String json = """
                {
                  "code": "SPEED10",
                  "discountType": "PERCENTAGE",
                  "discountValue": 10,
                  "startDate": "2026-01-01T00:00:00",
                  "endDate": "2026-12-31T23:59:59"
                }
                """;

        VoucherRequest request = objectMapper.readValue(json, VoucherRequest.class);

        assertThat(request.getCode()).isEqualTo("SPEED10");
        assertThat(request.getDiscountValue()).isEqualByComparingTo("10");
        assertThat(request.getStartDate()).isEqualTo(LocalDateTime.of(2026, 1, 1, 0, 0));
        assertThat(request.getEndDate()).isEqualTo(LocalDateTime.of(2026, 12, 31, 23, 59, 59));
    }

    @Test
    @DisplayName("TC-DTO-DES-COR-ED-01: JSON thiếu scheduledTime cho field null, không lỗi")
    void createOrder_MissingScheduledTimeIsNull() throws Exception {
        String json = """
                {
                  "pickupAddress": "1 Nguyen Trai",
                  "pickupContactName": "Nguyen Van A",
                  "pickupContactPhone": "0901234567",
                  "deliveryAddress": "2 Le Loi",
                  "deliveryContactName": "Tran Thi B",
                  "deliveryContactPhone": "0907654321",
                  "deliveryType": "INSTANT"
                }
                """;

        CreateOrderRequest request = objectMapper.readValue(json, CreateOrderRequest.class);

        assertThat(request.getScheduledTime()).isNull();
        assertThat(request.getDeliveryType()).isEqualTo("INSTANT");
    }

    @Test
    @DisplayName("TC-DTO-DES-COR-EX-01: scheduledTime sai định dạng ném JsonProcessingException")
    void createOrder_InvalidScheduledTimeThrows() {
        String json = """
                {
                  "scheduledTime": "not-a-date"
                }
                """;

        assertThatThrownBy(() -> objectMapper.readValue(json, CreateOrderRequest.class))
                .isInstanceOf(JsonProcessingException.class);
    }

    @Test
    @DisplayName("TC-DTO-DES-COR-EX-02: packageWeight sai kiểu ném JsonProcessingException")
    void createOrder_InvalidPackageWeightThrows() {
        String json = """
                {
                  "packageWeight": "abc"
                }
                """;

        assertThatThrownBy(() -> objectMapper.readValue(json, CreateOrderRequest.class))
                .isInstanceOf(JsonProcessingException.class);
    }

    @Test
    @DisplayName("TC-DTO-DES-VCH-EX-01: startDate sai định dạng ném JsonProcessingException")
    void voucher_InvalidStartDateThrows() {
        String json = """
                {
                  "startDate": "not-a-date"
                }
                """;

        assertThatThrownBy(() -> objectMapper.readValue(json, VoucherRequest.class))
                .isInstanceOf(JsonProcessingException.class);
    }
}
