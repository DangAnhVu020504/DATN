package com.speed.delivery.dto.request;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DisplayName("Request DTO validation tests")
class RequestValidationTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private void assertNoViolations(Object request) {
        assertThat(validator.validate(request)).isEmpty();
    }

    private void assertViolation(Object request, String field, String message) {
        Set<ConstraintViolation<Object>> violations = validator.validate(request);
        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage)
                .contains(tuple(field, message));
    }

    private static AddressRequest.AddressRequestBuilder validAddress() {
        return AddressRequest.builder()
                .label("Home")
                .contactName("Nguyen Van A")
                .contactPhone("0901234567")
                .addressLine("1 Nguyen Trai")
                .ward("Ward 1")
                .district("District 1")
                .city("Ho Chi Minh")
                .latitude(10.0)
                .longitude(106.0)
                .isDefault(true);
    }

    private static ChangePasswordRequest.ChangePasswordRequestBuilder validChangePassword() {
        return ChangePasswordRequest.builder()
                .currentPassword("oldSecret")
                .newPassword("newSecret");
    }

    private static CreateOrderRequest.CreateOrderRequestBuilder validOrder() {
        return CreateOrderRequest.builder()
                .pickupAddress("1 Nguyen Trai")
                .pickupContactName("Nguyen Van A")
                .pickupContactPhone("0901234567")
                .deliveryAddress("2 Le Loi")
                .deliveryContactName("Tran Thi B")
                .deliveryContactPhone("0907654321")
                .packageWeight(new BigDecimal("2.5"))
                .deliveryType("INSTANT");
    }

    private static LoginRequest.LoginRequestBuilder validLogin() {
        return LoginRequest.builder()
                .email("user@speed.vn")
                .password("secret123");
    }

    private static RegisterRequest.RegisterRequestBuilder validRegister() {
        return RegisterRequest.builder()
                .email("user@speed.vn")
                .password("secret123")
                .fullName("Nguyen Van A")
                .phone("0901234567")
                .role("CUSTOMER");
    }

    private static UpdateProfileRequest.UpdateProfileRequestBuilder validProfile() {
        return UpdateProfileRequest.builder()
                .fullName("Nguyen Van A")
                .phone("0901234567")
                .avatarUrl("https://cdn.speed.vn/avatar.png");
    }

    private static VoucherRequest.VoucherRequestBuilder validVoucher() {
        return VoucherRequest.builder()
                .code("SPEED10")
                .description("Giam 10 phan tram")
                .discountType("PERCENTAGE")
                .discountValue(new BigDecimal("10"))
                .minOrderValue(new BigDecimal("50000"))
                .usageLimit(100)
                .startDate(LocalDateTime.of(2026, 1, 1, 0, 0))
                .endDate(LocalDateTime.of(2026, 12, 31, 23, 59));
    }

    @Test
    @DisplayName("TC-DTO-REQ-ADR-HP-01: AddressRequest hợp lệ không có violation")
    void address_Valid() {
        assertNoViolations(validAddress().build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-ADR-ED-01: AddressRequest contactName rỗng vi phạm NotBlank")
    void address_BlankContactName() {
        assertViolation(validAddress().contactName("").build(), "contactName",
                "Tên liên hệ không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-ADR-ED-02: AddressRequest contactPhone rỗng vi phạm NotBlank")
    void address_BlankContactPhone() {
        assertViolation(validAddress().contactPhone("").build(), "contactPhone",
                "SĐT liên hệ không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-ADR-ED-03: AddressRequest addressLine rỗng vi phạm NotBlank")
    void address_BlankAddressLine() {
        assertViolation(validAddress().addressLine("").build(), "addressLine",
                "Địa chỉ không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-ADR-ED-04: AddressRequest contactName chỉ khoảng trắng vi phạm NotBlank")
    void address_WhitespaceContactName() {
        assertViolation(validAddress().contactName("   ").build(), "contactName",
                "Tên liên hệ không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-CHP-HP-01: ChangePasswordRequest hợp lệ không có violation")
    void changePassword_Valid() {
        assertNoViolations(validChangePassword().build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-CHP-ED-01: currentPassword rỗng vi phạm NotBlank")
    void changePassword_BlankCurrentPassword() {
        assertViolation(validChangePassword().currentPassword("").build(), "currentPassword",
                "Mật khẩu hiện tại không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-CHP-ED-02: newPassword rỗng vi phạm NotBlank")
    void changePassword_BlankNewPassword() {
        assertViolation(validChangePassword().newPassword("").build(), "newPassword",
                "Mật khẩu mới không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-CHP-ED-03: newPassword 5 ký tự vi phạm Size")
    void changePassword_ShortNewPassword() {
        assertViolation(validChangePassword().newPassword("12345").build(), "newPassword",
                "Mật khẩu mới phải từ 6 đến 100 ký tự");
    }

    @Test
    @DisplayName("TC-DTO-REQ-CHP-ED-04: newPassword 101 ký tự vi phạm Size")
    void changePassword_LongNewPassword() {
        assertViolation(validChangePassword().newPassword("a".repeat(101)).build(), "newPassword",
                "Mật khẩu mới phải từ 6 đến 100 ký tự");
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-HP-01: CreateOrderRequest hợp lệ không có violation")
    void createOrder_Valid() {
        assertNoViolations(validOrder().build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-ED-01: pickupAddress rỗng vi phạm NotBlank")
    void createOrder_BlankPickupAddress() {
        assertViolation(validOrder().pickupAddress("").build(), "pickupAddress",
                "Địa chỉ lấy hàng không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-ED-02: pickupContactName rỗng vi phạm NotBlank")
    void createOrder_BlankPickupContactName() {
        assertViolation(validOrder().pickupContactName("").build(), "pickupContactName",
                "Tên người gửi không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-ED-03: pickupContactPhone rỗng vi phạm NotBlank")
    void createOrder_BlankPickupContactPhone() {
        assertViolation(validOrder().pickupContactPhone("").build(), "pickupContactPhone",
                "SĐT người gửi không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-ED-04: deliveryAddress rỗng vi phạm NotBlank")
    void createOrder_BlankDeliveryAddress() {
        assertViolation(validOrder().deliveryAddress("").build(), "deliveryAddress",
                "Địa chỉ giao hàng không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-ED-05: deliveryContactName rỗng vi phạm NotBlank")
    void createOrder_BlankDeliveryContactName() {
        assertViolation(validOrder().deliveryContactName("").build(), "deliveryContactName",
                "Tên người nhận không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-ED-06: deliveryContactPhone rỗng vi phạm NotBlank")
    void createOrder_BlankDeliveryContactPhone() {
        assertViolation(validOrder().deliveryContactPhone("").build(), "deliveryContactPhone",
                "SĐT người nhận không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-ED-07: deliveryType rỗng vi phạm NotBlank")
    void createOrder_BlankDeliveryType() {
        assertViolation(validOrder().deliveryType("").build(), "deliveryType",
                "Loại giao hàng không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-ED-08: packageWeight âm vi phạm DecimalMin")
    void createOrder_NegativePackageWeight() {
        assertViolation(validOrder().packageWeight(new BigDecimal("-0.1")).build(), "packageWeight",
                "Khối lượng không hợp lệ");
    }

    @Test
    @DisplayName("TC-DTO-REQ-COR-ED-09: packageWeight bằng 0 hợp lệ tại biên")
    void createOrder_ZeroPackageWeightIsValid() {
        assertNoViolations(validOrder().packageWeight(BigDecimal.ZERO).build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-LGN-HP-01: LoginRequest hợp lệ không có violation")
    void login_Valid() {
        assertNoViolations(validLogin().build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-LGN-ED-01: email rỗng vi phạm NotBlank")
    void login_BlankEmail() {
        assertViolation(validLogin().email("").build(), "email",
                "Email không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-LGN-ED-02: email sai định dạng vi phạm Email")
    void login_InvalidEmail() {
        assertViolation(validLogin().email("not-an-email").build(), "email",
                "Email không hợp lệ");
    }

    @Test
    @DisplayName("TC-DTO-REQ-LGN-ED-03: password rỗng vi phạm NotBlank")
    void login_BlankPassword() {
        assertViolation(validLogin().password("").build(), "password",
                "Mật khẩu không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-LGN-ED-04: password 5 ký tự vi phạm Size")
    void login_ShortPassword() {
        assertViolation(validLogin().password("12345").build(), "password",
                "Mật khẩu phải có ít nhất 6 ký tự");
    }

    @Test
    @DisplayName("TC-DTO-REQ-RFT-HP-01: RefreshTokenRequest hợp lệ không có violation")
    void refreshToken_Valid() {
        assertNoViolations(RefreshTokenRequest.builder().refreshToken("refresh-token").build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-RFT-ED-01: refreshToken rỗng vi phạm NotBlank")
    void refreshToken_Blank() {
        assertViolation(RefreshTokenRequest.builder().refreshToken("").build(), "refreshToken",
                "Refresh token không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-HP-01: RegisterRequest hợp lệ không có violation")
    void register_Valid() {
        assertNoViolations(validRegister().build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-01: email rỗng vi phạm NotBlank")
    void register_BlankEmail() {
        assertViolation(validRegister().email("").build(), "email",
                "Email không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-02: email sai định dạng vi phạm Email")
    void register_InvalidEmail() {
        assertViolation(validRegister().email("not-an-email").build(), "email",
                "Email không hợp lệ");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-03: password rỗng vi phạm NotBlank")
    void register_BlankPassword() {
        assertViolation(validRegister().password("").build(), "password",
                "Mật khẩu không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-04: password 5 ký tự vi phạm Size")
    void register_ShortPassword() {
        assertViolation(validRegister().password("12345").build(), "password",
                "Mật khẩu phải từ 6 đến 100 ký tự");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-05: password 101 ký tự vi phạm Size")
    void register_LongPassword() {
        assertViolation(validRegister().password("a".repeat(101)).build(), "password",
                "Mật khẩu phải từ 6 đến 100 ký tự");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-06: fullName rỗng vi phạm NotBlank")
    void register_BlankFullName() {
        assertViolation(validRegister().fullName("").build(), "fullName",
                "Họ tên không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-07: fullName 1 ký tự vi phạm Size")
    void register_ShortFullName() {
        assertViolation(validRegister().fullName("A").build(), "fullName",
                "Họ tên phải từ 2 đến 100 ký tự");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-08: fullName 101 ký tự vi phạm Size")
    void register_LongFullName() {
        assertViolation(validRegister().fullName("a".repeat(101)).build(), "fullName",
                "Họ tên phải từ 2 đến 100 ký tự");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-09: phone rỗng vi phạm NotBlank")
    void register_BlankPhone() {
        assertViolation(validRegister().phone("").build(), "phone",
                "Số điện thoại không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-10: phone sai định dạng vi phạm Pattern")
    void register_InvalidPhone() {
        assertViolation(validRegister().phone("12345").build(), "phone",
                "Số điện thoại không hợp lệ");
    }

    @Test
    @DisplayName("TC-DTO-REQ-REG-ED-11: role rỗng vi phạm NotBlank")
    void register_BlankRole() {
        assertViolation(validRegister().role("").build(), "role",
                "Vai trò không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-UPD-HP-01: UpdateProfileRequest hợp lệ không có violation")
    void updateProfile_Valid() {
        assertNoViolations(validProfile().build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-UPD-ED-01: fullName 1 ký tự vi phạm Size")
    void updateProfile_ShortFullName() {
        assertViolation(validProfile().fullName("A").build(), "fullName",
                "Họ tên phải từ 2 đến 100 ký tự");
    }

    @Test
    @DisplayName("TC-DTO-REQ-UPD-ED-02: fullName 101 ký tự vi phạm Size")
    void updateProfile_LongFullName() {
        assertViolation(validProfile().fullName("a".repeat(101)).build(), "fullName",
                "Họ tên phải từ 2 đến 100 ký tự");
    }

    @Test
    @DisplayName("TC-DTO-REQ-UPD-ED-03: fullName 2 và 100 ký tự hợp lệ tại biên")
    void updateProfile_BoundaryFullNameIsValid() {
        assertNoViolations(validProfile().fullName("ab").build());
        assertNoViolations(validProfile().fullName("a".repeat(100)).build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-VCH-HP-01: VoucherRequest hợp lệ không có violation")
    void voucher_Valid() {
        assertNoViolations(validVoucher().build());
    }

    @Test
    @DisplayName("TC-DTO-REQ-VCH-ED-01: code rỗng vi phạm NotBlank")
    void voucher_BlankCode() {
        assertViolation(validVoucher().code("").build(), "code",
                "Mã voucher không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-VCH-ED-02: discountType rỗng vi phạm NotBlank")
    void voucher_BlankDiscountType() {
        assertViolation(validVoucher().discountType("").build(), "discountType",
                "Loại giảm giá không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-VCH-ED-03: discountValue null vi phạm NotNull")
    void voucher_NullDiscountValue() {
        assertViolation(validVoucher().discountValue(null).build(), "discountValue",
                "Giá trị giảm không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-VCH-ED-04: discountValue bằng 0 vi phạm Positive")
    void voucher_ZeroDiscountValue() {
        assertViolation(validVoucher().discountValue(BigDecimal.ZERO).build(), "discountValue",
                "Giá trị giảm phải lớn hơn 0");
    }

    @Test
    @DisplayName("TC-DTO-REQ-VCH-ED-05: discountValue âm vi phạm Positive")
    void voucher_NegativeDiscountValue() {
        assertViolation(validVoucher().discountValue(new BigDecimal("-1")).build(), "discountValue",
                "Giá trị giảm phải lớn hơn 0");
    }

    @Test
    @DisplayName("TC-DTO-REQ-VCH-ED-06: startDate null vi phạm NotNull")
    void voucher_NullStartDate() {
        assertViolation(validVoucher().startDate(null).build(), "startDate",
                "Ngày bắt đầu không được để trống");
    }

    @Test
    @DisplayName("TC-DTO-REQ-VCH-ED-07: endDate null vi phạm NotNull")
    void voucher_NullEndDate() {
        assertViolation(validVoucher().endDate(null).build(), "endDate",
                "Ngày kết thúc không được để trống");
    }
}
