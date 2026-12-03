package com.speed.delivery.experiment.nomock;

import com.speed.delivery.dto.request.LoginRequest;
import com.speed.delivery.dto.request.RefreshTokenRequest;
import com.speed.delivery.dto.request.RegisterRequest;
import com.speed.delivery.dto.response.JwtResponse;
import com.speed.delivery.entity.User;
import com.speed.delivery.exception.DuplicateResourceException;
import com.speed.delivery.exception.UnauthorizedException;
import com.speed.delivery.repository.RefreshTokenRepository;
import com.speed.delivery.repository.RoleRepository;
import com.speed.delivery.repository.UserRepository;
import com.speed.delivery.service.impl.AuthServiceImpl;
import com.speed.delivery.support.EntityFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phương án B (No-Mock) - AuthServiceImpl với Repository thật + H2, Security thật
 * ({@code BCryptPasswordEncoder}, {@code AuthenticationManager}, {@code JwtTokenProvider}).
 * Đối chứng 1-1 với {@code AuthServiceImplTest} (Phương án A - Mock).
 */
@Tag("exp-nomock")
@DisplayName("[No-Mock] AuthServiceImpl - Repository thật + H2 + Security thật")
class AuthNoMockExperimentTest extends AbstractNoMockExperiment {

    private static final String PASSWORD = "secret123";

    @Autowired private AuthServiceImpl authService;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String email;

    @BeforeEach
    void seed() {
        roleRepository.save(EntityFixtures.role("ROLE_CUSTOMER"));
        email = "auth-" + System.nanoTime() + "@speed.vn";
    }

    private User persistActiveUser() {
        User user = EntityFixtures.user(email, "0901234567");
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.getRoles().add(roleRepository.findByName("ROLE_CUSTOMER").orElseThrow());
        return userRepository.save(user);
    }

    @Test
    @DisplayName("AU-01: Đăng ký thành công - tạo user + profile Customer + trả token")
    void au01_register_success() {
        RegisterRequest request = RegisterRequest.builder()
                .email(email).password(PASSWORD).fullName("Nguyen Van A")
                .phone("0901234567").role("CUSTOMER").build();

        JwtResponse response = authService.register(request);

        assertThat(response.getAccessToken()).isNotBlank();
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getCustomerId()).isNotNull();
        assertThat(response.getEmail()).isEqualTo(email);
        assertThat(userRepository.existsByEmail(email)).isTrue();
    }

    @Test
    @DisplayName("AU-02: Đăng ký - email trùng lặp → DuplicateResourceException")
    void au02_register_duplicateEmail() {
        persistActiveUser();

        RegisterRequest request = RegisterRequest.builder()
                .email(email).password(PASSWORD).fullName("Nguyen Van B")
                .phone("0909999999").role("CUSTOMER").build();

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class);

        assertThat(userRepository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("AU-03: Đăng nhập thành công - trả access + refresh token")
    void au03_login_success() {
        persistActiveUser();

        JwtResponse response = authService.login(
                LoginRequest.builder().email(email).password(PASSWORD).build());

        assertThat(response.getAccessToken()).isNotBlank();
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getEmail()).isEqualTo(email);
        assertThat(response.getRoles()).contains("ROLE_CUSTOMER");
    }

    @Test
    @DisplayName("AU-04: Đăng nhập - sai mật khẩu → BadCredentialsException, không tạo token")
    void au04_login_wrongPassword() {
        persistActiveUser();

        assertThatThrownBy(() -> authService.login(
                LoginRequest.builder().email(email).password("wrong-password").build()))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(refreshTokenRepository.count()).isZero();
    }

    @Test
    @DisplayName("AU-05: Refresh token không hợp lệ → UnauthorizedException, không tạo token mới")
    void au05_refresh_invalidToken() {
        assertThatThrownBy(() -> authService.refreshToken(new RefreshTokenRequest("invalid-token")))
                .isInstanceOf(UnauthorizedException.class);

        assertThat(refreshTokenRepository.count()).isZero();
    }

    @Test
    @DisplayName("AU-06: Logout khi token không tồn tại - không ném ngoại lệ, không thu hồi token")
    void au06_logout_noToken() {
        persistActiveUser();

        assertThatCode(() -> authService.logout(email, "missing-token"))
                .doesNotThrowAnyException();

        assertThat(refreshTokenRepository.findByTokenAndIsRevokedFalse("missing-token")).isEmpty();
        assertThat(refreshTokenRepository.count()).isZero();
    }
}
