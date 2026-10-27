package com.speed.delivery.exception;

import com.speed.delivery.dto.response.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GlobalExceptionHandler tests")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("TC-EXC-HND-HP-01: ResourceNotFoundException trả 404 với message gốc")
    void resourceNotFound_Returns404() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleResourceNotFound(new ResourceNotFoundException("x"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo("x");
    }

    @Test
    @DisplayName("TC-EXC-HND-HP-02: DuplicateResourceException trả 409")
    void duplicateResource_Returns409() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleDuplicateResource(new DuplicateResourceException("x"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo("x");
    }

    @Test
    @DisplayName("TC-EXC-HND-HP-03: BadRequestException trả 400")
    void badRequest_Returns400() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleBadRequest(new BadRequestException("x"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo("x");
    }

    @Test
    @DisplayName("TC-EXC-HND-HP-04: UnauthorizedException trả 401")
    void unauthorized_Returns401() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleUnauthorized(new UnauthorizedException("x"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo("x");
    }

    @Test
    @DisplayName("TC-EXC-HND-HP-05: BadCredentialsException trả 401 với message cố định")
    void badCredentials_ReturnsFixedMessage() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleBadCredentials(new BadCredentialsException("secret"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo("Email hoặc mật khẩu không chính xác");
        assertThat(response.getBody().getMessage()).doesNotContain("secret");
    }

    @Test
    @DisplayName("TC-EXC-HND-HP-06: AccessDeniedException trả 403 với message cố định")
    void accessDenied_ReturnsFixedMessage() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleAccessDenied(new AccessDeniedException("secret"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage())
                .isEqualTo("Bạn không có quyền truy cập tài nguyên này");
        assertThat(response.getBody().getMessage()).doesNotContain("secret");
    }

    @Test
    @DisplayName("TC-EXC-HND-HP-07: PaymentFailedException trả 402")
    void paymentFailed_Returns402() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handlePaymentFailed(new PaymentFailedException("x"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PAYMENT_REQUIRED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo("x");
    }

    @Test
    @DisplayName("TC-EXC-HND-HP-08: VoucherExpiredException trả 400")
    void voucherExpired_Returns400() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleVoucherExpired(new VoucherExpiredException("x"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo("x");
    }

    @Test
    @DisplayName("TC-EXC-HND-ED-01: Validation error trả 400 với map 2 field/message")
    void validationErrors_ReturnsFieldMap() throws Exception {
        MethodParameter parameter = new MethodParameter(
                String.class.getDeclaredMethod("substring", int.class), 0);
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "Email không hợp lệ"));
        bindingResult.addError(new FieldError("request", "password", "Mật khẩu quá ngắn"));
        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(parameter, bindingResult);

        ResponseEntity<ApiResponse<Map<String, String>>> response =
                handler.handleValidationErrors(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo("Dữ liệu không hợp lệ");
        assertThat(response.getBody().getErrors())
                .containsExactlyInAnyOrderEntriesOf(Map.of(
                        "email", "Email không hợp lệ",
                        "password", "Mật khẩu quá ngắn"));
    }

    @Test
    @DisplayName("TC-EXC-HND-EX-01: Exception chung trả 500, message cố định, không lộ chi tiết")
    void genericException_ReturnsFixedMessage() {
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleGenericException(new IllegalStateException("secret"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage())
                .isEqualTo("Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.");
        assertThat(response.getBody().getMessage()).doesNotContain("secret");
    }
}
