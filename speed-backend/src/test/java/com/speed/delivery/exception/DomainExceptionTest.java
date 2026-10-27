package com.speed.delivery.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DomainException tests")
class DomainExceptionTest {

    @Test
    @DisplayName("TC-EXC-DOM-HP-01: BadRequestException giữ message và map 400")
    void badRequest_MessageAndStatus() {
        BadRequestException exception = new BadRequestException("m");

        assertThat(exception.getMessage()).isEqualTo("m");
        assertThat(responseStatusOf(BadRequestException.class)).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("TC-EXC-DOM-HP-02: ResourceNotFoundException giữ message và map 404")
    void resourceNotFound_MessageAndStatus() {
        ResourceNotFoundException exception = new ResourceNotFoundException("m");

        assertThat(exception.getMessage()).isEqualTo("m");
        assertThat(responseStatusOf(ResourceNotFoundException.class)).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("TC-EXC-DOM-HP-03: ResourceNotFoundException format message theo resource/field/value")
    void resourceNotFound_FormattedMessage() {
        ResourceNotFoundException exception = new ResourceNotFoundException("User", "id", 1L);

        assertThat(exception.getMessage()).isEqualTo("User không tìm thấy với id: '1'");
    }

    @Test
    @DisplayName("TC-EXC-DOM-HP-04: DuplicateResourceException giữ message và map 409")
    void duplicateResource_MessageAndStatus() {
        DuplicateResourceException exception = new DuplicateResourceException("m");

        assertThat(exception.getMessage()).isEqualTo("m");
        assertThat(responseStatusOf(DuplicateResourceException.class)).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("TC-EXC-DOM-HP-05: UnauthorizedException giữ message và map 401")
    void unauthorized_MessageAndStatus() {
        UnauthorizedException exception = new UnauthorizedException("m");

        assertThat(exception.getMessage()).isEqualTo("m");
        assertThat(responseStatusOf(UnauthorizedException.class)).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("TC-EXC-DOM-HP-06: VoucherExpiredException giữ message và không có @ResponseStatus")
    void voucherExpired_MessageAndNoStatus() {
        VoucherExpiredException exception = new VoucherExpiredException("m");

        assertThat(exception.getMessage()).isEqualTo("m");
        assertThat(VoucherExpiredException.class.getAnnotation(ResponseStatus.class)).isNull();
    }

    @Test
    @DisplayName("TC-EXC-DOM-HP-07: PaymentFailedException giữ message và không có @ResponseStatus")
    void paymentFailed_MessageAndNoStatus() {
        PaymentFailedException exception = new PaymentFailedException("m");

        assertThat(exception.getMessage()).isEqualTo("m");
        assertThat(PaymentFailedException.class.getAnnotation(ResponseStatus.class)).isNull();
    }

    @Test
    @DisplayName("TC-EXC-DOM-ED-01: Constructor nhận message null không ném và giữ null")
    void nullMessage_IsAccepted() {
        BadRequestException exception = new BadRequestException(null);

        assertThat(exception.getMessage()).isNull();
    }

    private static HttpStatus responseStatusOf(Class<?> exceptionType) {
        ResponseStatus annotation = exceptionType.getAnnotation(ResponseStatus.class);
        assertThat(annotation).isNotNull();
        return annotation.value();
    }
}
