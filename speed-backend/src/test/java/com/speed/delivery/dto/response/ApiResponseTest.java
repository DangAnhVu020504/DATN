package com.speed.delivery.dto.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.speed.delivery.support.TestObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ApiResponse tests")
class ApiResponseTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = TestObjectMapper.create();
    }

    private JsonNode toJson(Object dto) throws Exception {
        return objectMapper.readTree(objectMapper.writeValueAsString(dto));
    }

    @Test
    @DisplayName("TC-DTO-API-HP-01: success(data) đặt success, message mặc định, data, timestamp")
    void successWithData() {
        Map<String, String> data = Map.of("key", "value");

        ApiResponse<Map<String, String>> response = ApiResponse.success(data);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getMessage()).isEqualTo("Thành công");
        assertThat(response.getData()).isEqualTo(data);
        assertThat(response.getTimestamp()).isNotNull();
    }

    @Test
    @DisplayName("TC-DTO-API-HP-02: success(message, data) giữ đúng message và data")
    void successWithMessageAndData() {
        ApiResponse<String> response = ApiResponse.success("Đã tạo", "payload");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getMessage()).isEqualTo("Đã tạo");
        assertThat(response.getData()).isEqualTo("payload");
    }

    @Test
    @DisplayName("TC-DTO-API-HP-03: success(message) để data null")
    void successWithMessageOnly() {
        ApiResponse<Void> response = ApiResponse.success("Đã xử lý");

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getMessage()).isEqualTo("Đã xử lý");
        assertThat(response.getData()).isNull();
    }

    @Test
    @DisplayName("TC-DTO-API-HP-04: error(message) đặt success false và data null")
    void errorWithMessage() {
        ApiResponse<Void> response = ApiResponse.error("Có lỗi");

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getMessage()).isEqualTo("Có lỗi");
        assertThat(response.getData()).isNull();
    }

    @Test
    @DisplayName("TC-DTO-API-HP-05: validationError(map) đặt message và errors")
    void validationErrorWithMap() {
        Map<String, String> errors = Map.of("email", "Email không hợp lệ");

        ApiResponse<Map<String, String>> response = ApiResponse.validationError(errors);

        assertThat(response.isSuccess()).isFalse();
        assertThat(response.getMessage()).isEqualTo("Dữ liệu không hợp lệ");
        assertThat(response.getErrors()).isEqualTo(errors);
    }

    @Test
    @DisplayName("TC-DTO-API-ED-01: data/errors null bị bỏ khỏi JSON, timestamp là chuỗi ISO")
    void nullFieldsAreOmitted() throws Exception {
        ApiResponse<Void> response = ApiResponse.error("Có lỗi");

        JsonNode json = toJson(response);

        assertThat(json.has("data")).isFalse();
        assertThat(json.has("errors")).isFalse();
        assertThat(json.get("timestamp").isTextual()).isTrue();
        assertThat(json.get("timestamp").asText())
                .matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?");
    }
}
