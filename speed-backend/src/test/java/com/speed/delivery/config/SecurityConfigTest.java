package com.speed.delivery.config;

import com.speed.delivery.security.JwtAuthenticationFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
@DisplayName("SecurityConfig bean tests")
class SecurityConfigTest {

    @Mock
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Mock
    private AuthenticationConfiguration authenticationConfiguration;

    @Mock
    private AuthenticationManager authenticationManager;

    private SecurityConfig securityConfig;

    @BeforeEach
    void setUp() {
        securityConfig = new SecurityConfig(jwtAuthenticationFilter);
    }

    @Test
    @DisplayName("TC-CFG-SEC-HP-01: PasswordEncoder dùng BCrypt và match đúng mật khẩu")
    void passwordEncoder_Bcrypt() {
        PasswordEncoder encoder = securityConfig.passwordEncoder();

        String hash = encoder.encode("Secret123");

        assertThat(hash).startsWith("$2");
        assertThat(encoder.matches("Secret123", hash)).isTrue();
        assertThat(encoder.matches("WrongSecret", hash)).isFalse();
    }

    @Test
    @DisplayName("TC-CFG-SEC-HP-02: CORS cấu hình đúng origins, methods, headers, credentials, maxAge")
    void corsConfigurationSource_TwoOrigins() {
        ReflectionTestUtils.setField(securityConfig, "allowedOrigins", "http://a,http://b");

        CorsConfigurationSource source = securityConfig.corsConfigurationSource();
        CorsConfiguration config = source.getCorsConfiguration(new MockHttpServletRequest("GET", "/any"));

        assertThat(config).isNotNull();
        assertThat(config.getAllowedOrigins()).containsExactly("http://a", "http://b");
        assertThat(config.getAllowedMethods())
                .containsExactlyInAnyOrder("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS");
        assertThat(config.getAllowedHeaders()).containsExactly("*");
        assertThat(config.getAllowCredentials()).isTrue();
        assertThat(config.getMaxAge()).isEqualTo(3600L);
    }

    @Test
    @DisplayName("TC-CFG-SEC-HP-03: authenticationManager ủy quyền cho AuthenticationConfiguration")
    void authenticationManager_DelegatesToConfiguration() throws Exception {
        given(authenticationConfiguration.getAuthenticationManager()).willReturn(authenticationManager);

        AuthenticationManager result = securityConfig.authenticationManager(authenticationConfiguration);

        assertThat(result).isSameAs(authenticationManager);
        then(authenticationConfiguration).should().getAuthenticationManager();
    }

    @Test
    @DisplayName("TC-CFG-SEC-ED-01: Một origin đơn vẫn được tách đúng")
    void corsConfigurationSource_SingleOrigin() {
        ReflectionTestUtils.setField(securityConfig, "allowedOrigins", "http://a");

        CorsConfigurationSource source = securityConfig.corsConfigurationSource();
        CorsConfiguration config = source.getCorsConfiguration(new MockHttpServletRequest("GET", "/any"));

        assertThat(config).isNotNull();
        assertThat(config.getAllowedOrigins()).containsExactly("http://a");
    }
}
