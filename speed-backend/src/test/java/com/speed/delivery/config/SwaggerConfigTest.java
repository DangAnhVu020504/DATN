package com.speed.delivery.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("SwaggerConfig tests")
class SwaggerConfigTest {

    private OpenAPI openAPI;

    @BeforeEach
    void setUp() {
        openAPI = new SwaggerConfig().speedOpenAPI();
    }

    @Test
    @DisplayName("TC-CFG-SWG-HP-01: OpenAPI info có title, version, description, contact đúng")
    void openAPI_InfoIsCorrect() {
        Info info = openAPI.getInfo();

        assertThat(info).isNotNull();
        assertThat(info.getTitle()).isEqualTo("Speed Delivery API");
        assertThat(info.getVersion()).isEqualTo("1.0.0");
        assertThat(info.getDescription())
                .isEqualTo("API hệ thống giao hàng Speed - Đề tài nghiên cứu Mocking trong Unit Testing");

        Contact contact = info.getContact();
        assertThat(contact).isNotNull();
        assertThat(contact.getName()).isEqualTo("Speed Team");
        assertThat(contact.getEmail()).isEqualTo("admin@speed.vn");
    }

    @Test
    @DisplayName("TC-CFG-SWG-HP-02: Security requirement và Bearer scheme đúng HTTP/bearer/JWT")
    void openAPI_BearerSecurityScheme() {
        SecurityScheme scheme = openAPI.getComponents().getSecuritySchemes().get("Bearer Authentication");

        assertThat(scheme).isNotNull();
        assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(scheme.getScheme()).isEqualTo("bearer");
        assertThat(scheme.getBearerFormat()).isEqualTo("JWT");

        List<SecurityRequirement> security = openAPI.getSecurity();
        assertThat(security).hasSize(1);
        assertThat(security.get(0)).containsKey("Bearer Authentication");
    }

    @Test
    @DisplayName("TC-CFG-SWG-ED-01: Chỉ có đúng một security scheme và một requirement")
    void openAPI_NoRedundantSecurityConfiguration() {
        assertThat(openAPI.getComponents().getSecuritySchemes())
                .hasSize(1)
                .containsOnlyKeys("Bearer Authentication");
        assertThat(openAPI.getSecurity()).hasSize(1);
        assertThat(openAPI.getSecurity().get(0)).hasSize(1);
    }
}
