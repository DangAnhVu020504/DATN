package com.speed.delivery.dto.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.speed.delivery.support.TestObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Response DTO serialization tests")
class ResponseSerializationTest {

    private static final LocalDateTime SAMPLE_TIME = LocalDateTime.of(2026, 1, 2, 3, 4, 5);
    private static final String SAMPLE_TIME_TEXT = "2026-01-02T03:04:05";

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = TestObjectMapper.create();
    }

    private JsonNode toJson(Object dto) throws Exception {
        return objectMapper.readTree(objectMapper.writeValueAsString(dto));
    }

    private <T> T roundTrip(Object dto, Class<T> type) throws Exception {
        return objectMapper.readValue(objectMapper.writeValueAsString(dto), type);
    }

    @Test
    @DisplayName("TC-DTO-RES-ADR-HP-01: AddressResponse serialize camelCase và round-trip")
    void address_RoundTrip() throws Exception {
        AddressResponse response = AddressResponse.builder()
                .id(1L)
                .label("Home")
                .contactName("Nguyen Van A")
                .contactPhone("0901234567")
                .addressLine("1 Nguyen Trai")
                .ward("Ward 1")
                .district("District 1")
                .city("Ho Chi Minh")
                .latitude(10.5)
                .longitude(106.5)
                .isDefault(true)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("contactName").asText()).isEqualTo("Nguyen Van A");
        assertThat(json.get("addressLine").asText()).isEqualTo("1 Nguyen Trai");
        assertThat(json.get("isDefault").asBoolean()).isTrue();
        assertThat(json.get("latitude").asDouble()).isEqualTo(10.5);
        assertThat(roundTrip(response, AddressResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-DRV-HP-01: DriverResponse serialize camelCase và round-trip")
    void driver_RoundTrip() throws Exception {
        DriverResponse response = DriverResponse.builder()
                .id(1L)
                .userId(10L)
                .fullName("Nguyen Van Driver")
                .phone("0901234567")
                .email("driver@speed.vn")
                .avatarUrl("https://cdn.speed.vn/driver.png")
                .licensePlate("59A-12345")
                .vehicleType("MOTORBIKE")
                .status("ONLINE")
                .isAvailable(true)
                .rating(new BigDecimal("4.80"))
                .totalDeliveries(120)
                .totalEarnings(new BigDecimal("5000000"))
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("userId").asLong()).isEqualTo(10L);
        assertThat(json.get("licensePlate").asText()).isEqualTo("59A-12345");
        assertThat(json.get("isAvailable").asBoolean()).isTrue();
        assertThat(json.get("totalDeliveries").asInt()).isEqualTo(120);
        assertThat(roundTrip(response, DriverResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-DASH-HP-01: DashboardResponse serialize số liệu và round-trip")
    void dashboard_RoundTrip() throws Exception {
        DashboardResponse response = DashboardResponse.builder()
                .totalOrders(100)
                .totalCustomers(40)
                .totalDrivers(20)
                .totalRevenue(new BigDecimal("2500000"))
                .pendingOrders(5)
                .deliveringOrders(7)
                .completedOrders(80)
                .cancelledOrders(8)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("totalOrders").asLong()).isEqualTo(100L);
        assertThat(json.get("totalCustomers").asLong()).isEqualTo(40L);
        assertThat(json.get("totalRevenue").decimalValue()).isEqualByComparingTo("2500000");
        assertThat(json.get("deliveringOrders").asLong()).isEqualTo(7L);
        assertThat(roundTrip(response, DashboardResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-JWT-HP-01: JwtResponse serialize token/roles và round-trip")
    void jwt_RoundTrip() throws Exception {
        JwtResponse response = JwtResponse.builder()
                .accessToken("access-token")
                .refreshToken("refresh-token")
                .tokenType("Bearer")
                .userId(1L)
                .customerId(2L)
                .driverId(3L)
                .email("user@speed.vn")
                .fullName("Nguyen Van A")
                .roles(List.of("ROLE_CUSTOMER"))
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("accessToken").asText()).isEqualTo("access-token");
        assertThat(json.get("tokenType").asText()).isEqualTo("Bearer");
        assertThat(json.get("roles").isArray()).isTrue();
        assertThat(json.get("roles").get(0).asText()).isEqualTo("ROLE_CUSTOMER");
        assertThat(roundTrip(response, JwtResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-LOG-HP-01: LogResponse serialize createdAt ISO và round-trip")
    void log_RoundTrip() throws Exception {
        LogResponse response = LogResponse.builder()
                .id(1L)
                .userId(10L)
                .action("CREATE_ORDER")
                .entityType("Order")
                .entityId(42L)
                .details("created")
                .createdAt(SAMPLE_TIME)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("createdAt").isTextual()).isTrue();
        assertThat(json.get("createdAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(roundTrip(response, LogResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-NTF-HP-01: NotificationResponse serialize isRead và round-trip")
    void notification_RoundTrip() throws Exception {
        NotificationResponse response = NotificationResponse.builder()
                .id(1L)
                .title("Don hang moi")
                .message("Ban co don hang moi")
                .type("ORDER")
                .isRead(false)
                .referenceId(42L)
                .createdAt(SAMPLE_TIME)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("isRead").asBoolean()).isFalse();
        assertThat(json.get("createdAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(roundTrip(response, NotificationResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-ORH-HP-01: OrderHistoryResponse giữ nguyên chuỗi createdAt")
    void orderHistory_RoundTrip() throws Exception {
        OrderHistoryResponse response = OrderHistoryResponse.builder()
                .id(1L)
                .status("DELIVERED")
                .note("delivered")
                .changedBy(10L)
                .createdAt(SAMPLE_TIME_TEXT)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("createdAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);

        OrderHistoryResponse roundTripped = roundTrip(response, OrderHistoryResponse.class);
        assertThat(roundTripped.getId()).isEqualTo(1L);
        assertThat(roundTripped.getStatus()).isEqualTo("DELIVERED");
        assertThat(roundTripped.getNote()).isEqualTo("delivered");
        assertThat(roundTripped.getChangedBy()).isEqualTo(10L);
        assertThat(roundTripped.getCreatedAt()).isEqualTo(SAMPLE_TIME_TEXT);
    }

    @Test
    @DisplayName("TC-DTO-RES-ORD-HP-01: OrderResponse serialize đủ field và round-trip")
    void order_RoundTrip() throws Exception {
        OrderResponse response = OrderResponse.builder()
                .id(1L)
                .orderCode("ORD-001")
                .customerId(2L)
                .customerName("Nguyen Van A")
                .driverId(3L)
                .driverName("Tran Van B")
                .driverPhone("0907654321")
                .pickupAddress("1 Nguyen Trai")
                .pickupContactName("Nguyen Van A")
                .pickupContactPhone("0901234567")
                .deliveryAddress("2 Le Loi")
                .deliveryContactName("Tran Thi B")
                .deliveryContactPhone("0907654321")
                .packageDescription("Documents")
                .packageWeight(new BigDecimal("2.5"))
                .packageNote("Fragile")
                .distanceKm(new BigDecimal("3.5"))
                .basePrice(new BigDecimal("15000"))
                .distancePrice(new BigDecimal("5000"))
                .weightSurcharge(new BigDecimal("2000"))
                .discountAmount(new BigDecimal("1000"))
                .totalPrice(new BigDecimal("21000"))
                .status("DELIVERED")
                .deliveryType("INSTANT")
                .scheduledTime(SAMPLE_TIME)
                .createdAt(SAMPLE_TIME)
                .acceptedAt(SAMPLE_TIME)
                .deliveredAt(SAMPLE_TIME)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("orderCode").asText()).isEqualTo("ORD-001");
        assertThat(json.get("customerName").asText()).isEqualTo("Nguyen Van A");
        assertThat(json.get("driverPhone").asText()).isEqualTo("0907654321");
        assertThat(json.get("pickupContactPhone").asText()).isEqualTo("0901234567");
        assertThat(json.get("deliveryAddress").asText()).isEqualTo("2 Le Loi");
        assertThat(json.get("packageWeight").decimalValue()).isEqualByComparingTo("2.5");
        assertThat(json.get("distanceKm").decimalValue()).isEqualByComparingTo("3.5");
        assertThat(json.get("scheduledTime").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(json.get("acceptedAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(json.get("deliveredAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(roundTrip(response, OrderResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-ORD-ED-01: OrderResponse optional field null vẫn có key và round-trip null")
    void order_NullOptionalFieldsAreSerialized() throws Exception {
        OrderResponse response = OrderResponse.builder()
                .id(1L)
                .orderCode("ORD-002")
                .status("PENDING")
                .totalPrice(new BigDecimal("15000"))
                .build();

        JsonNode json = toJson(response);

        assertThat(json.has("driverId")).isTrue();
        assertThat(json.get("driverId").isNull()).isTrue();
        assertThat(json.has("driverName")).isTrue();
        assertThat(json.get("driverName").isNull()).isTrue();
        assertThat(json.has("scheduledTime")).isTrue();
        assertThat(json.get("scheduledTime").isNull()).isTrue();
        assertThat(json.has("acceptedAt")).isTrue();
        assertThat(json.get("acceptedAt").isNull()).isTrue();

        OrderResponse roundTripped = roundTrip(response, OrderResponse.class);
        assertThat(roundTripped.getDriverId()).isNull();
        assertThat(roundTripped.getDriverName()).isNull();
        assertThat(roundTripped.getScheduledTime()).isNull();
        assertThat(roundTripped.getAcceptedAt()).isNull();
    }

    @Test
    @DisplayName("TC-DTO-RES-REV-HP-01: ReviewResponse serialize createdAt ISO và round-trip")
    void review_RoundTrip() throws Exception {
        ReviewResponse response = ReviewResponse.builder()
                .id(1L)
                .orderId(2L)
                .customerName("Nguyen Van A")
                .driverName("Tran Van B")
                .rating(5)
                .comment("Great service")
                .createdAt(SAMPLE_TIME)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("orderId").asLong()).isEqualTo(2L);
        assertThat(json.get("createdAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(roundTrip(response, ReviewResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-TXN-HP-01: TransactionResponse serialize createdAt ISO và round-trip")
    void transaction_RoundTrip() throws Exception {
        TransactionResponse response = TransactionResponse.builder()
                .id(1L)
                .type("EARNING")
                .amount(new BigDecimal("50000"))
                .balanceAfter(new BigDecimal("150000"))
                .description("delivery earning")
                .orderId(2L)
                .createdAt(SAMPLE_TIME)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("balanceAfter").decimalValue()).isEqualByComparingTo("150000");
        assertThat(json.get("createdAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(roundTrip(response, TransactionResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-USER-HP-01: UserResponse giữ chuỗi createdAt và cờ isActive/isVerified")
    void user_RoundTrip() throws Exception {
        UserResponse response = UserResponse.builder()
                .id(1L)
                .email("user@speed.vn")
                .fullName("Nguyen Van A")
                .phone("0901234567")
                .avatarUrl("https://cdn.speed.vn/avatar.png")
                .isActive(true)
                .isVerified(false)
                .roles(List.of("ROLE_CUSTOMER"))
                .createdAt(SAMPLE_TIME_TEXT)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("isActive").asBoolean()).isTrue();
        assertThat(json.get("isVerified").asBoolean()).isFalse();
        assertThat(json.get("createdAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(roundTrip(response, UserResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-VCH-HP-01: VoucherResponse serialize ngày ISO và round-trip")
    void voucher_RoundTrip() throws Exception {
        VoucherResponse response = VoucherResponse.builder()
                .id(1L)
                .code("SPEED10")
                .description("Giam 10 phan tram")
                .discountType("PERCENTAGE")
                .discountValue(new BigDecimal("10"))
                .maxDiscount(new BigDecimal("50000"))
                .minOrderValue(new BigDecimal("100000"))
                .usageLimit(100)
                .usedCount(5)
                .startDate(SAMPLE_TIME)
                .endDate(SAMPLE_TIME)
                .isActive(true)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("startDate").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(json.get("endDate").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(json.get("isActive").asBoolean()).isTrue();
        assertThat(roundTrip(response, VoucherResponse.class)).isEqualTo(response);
    }

    @Test
    @DisplayName("TC-DTO-RES-WAL-HP-01: WalletResponse serialize ngày ISO và round-trip")
    void wallet_RoundTrip() throws Exception {
        WalletResponse response = WalletResponse.builder()
                .id(1L)
                .driverId(2L)
                .driverName("Tran Van B")
                .balance(new BigDecimal("250000"))
                .createdAt(SAMPLE_TIME)
                .updatedAt(SAMPLE_TIME)
                .build();

        JsonNode json = toJson(response);

        assertThat(json.get("driverName").asText()).isEqualTo("Tran Van B");
        assertThat(json.get("createdAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(json.get("updatedAt").asText()).isEqualTo(SAMPLE_TIME_TEXT);
        assertThat(roundTrip(response, WalletResponse.class)).isEqualTo(response);
    }
}
