package com.speed.delivery.controller;

import com.speed.delivery.dto.request.ChangePasswordRequest;
import com.speed.delivery.dto.request.LoginRequest;
import com.speed.delivery.dto.request.RefreshTokenRequest;
import com.speed.delivery.dto.request.RegisterRequest;
import com.speed.delivery.dto.request.UpdateProfileRequest;
import com.speed.delivery.dto.response.JwtResponse;
import com.speed.delivery.dto.response.UserResponse;
import com.speed.delivery.exception.DuplicateResourceException;
import com.speed.delivery.exception.UnauthorizedException;
import com.speed.delivery.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController Unit Tests")
class AuthControllerTest extends ControllerTestSupport {

    private static final String VALID_REGISTER = """
            {"email":"test@speed.vn","password":"Password123","fullName":"Nguyen Van Test",\
            "phone":"0901234567","role":"CUSTOMER"}""";
    private static final String VALID_LOGIN = """
            {"email":"test@speed.vn","password":"Password123"}""";
    private static final String VALID_REFRESH = """
            {"refreshToken":"refresh-token"}""";
    private static final String VALID_CHANGE_PASSWORD = """
            {"currentPassword":"OldPassword123","newPassword":"NewPassword123"}""";
    private static final String INVALID_CHANGE_PASSWORD = """
            {"currentPassword":"OldPassword123","newPassword":"123"}""";
    private static final String VALID_UPDATE_PROFILE = """
            {"fullName":"Nguyen Van Test","phone":"0901234567",\
            "avatarUrl":"https://cdn.speed.vn/avatar.png"}""";

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;
    private JwtResponse jwtResponse;
    private UserResponse userResponse;

    @BeforeEach
    void setUp() {
        mockMvc = mockMvcFor(authController);
        jwtResponse = JwtResponse.builder()
                .accessToken("access-token")
                .refreshToken("refresh-token")
                .tokenType("Bearer")
                .userId(1L)
                .customerId(2L)
                .driverId(null)
                .email(AUTH_EMAIL)
                .fullName("Nguyen Van Test")
                .roles(List.of("ROLE_CUSTOMER"))
                .build();
        userResponse = UserResponse.builder()
                .id(1L)
                .email(AUTH_EMAIL)
                .fullName("Nguyen Van Test")
                .phone("0901234567")
                .isActive(true)
                .isVerified(true)
                .roles(List.of("ROLE_CUSTOMER"))
                .build();
    }

    @Test
    @DisplayName("AU-TC01: Đăng ký thành công trả 201 và delegate RegisterRequest đầy đủ")
    void register_Success() throws Exception {
        given(authService.register(any(RegisterRequest.class))).willReturn(jwtResponse);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REGISTER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đăng ký thành công"))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"))
                .andExpect(jsonPath("$.data.userId").value(1))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<RegisterRequest> captor = ArgumentCaptor.forClass(RegisterRequest.class);
        then(authService).should().register(captor.capture());
        then(authService).shouldHaveNoMoreInteractions();

        assertThat(captor.getValue().getEmail()).isEqualTo(AUTH_EMAIL);
        assertThat(captor.getValue().getPassword()).isEqualTo("Password123");
        assertThat(captor.getValue().getFullName()).isEqualTo("Nguyen Van Test");
        assertThat(captor.getValue().getPhone()).isEqualTo("0901234567");
        assertThat(captor.getValue().getRole()).isEqualTo("CUSTOMER");
    }

    @Test
    @DisplayName("AU-TC02: Đăng nhập thành công trả 200 và delegate LoginRequest")
    void login_Success() throws Exception {
        given(authService.login(any(LoginRequest.class))).willReturn(jwtResponse);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_LOGIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đăng nhập thành công"))
                .andExpect(jsonPath("$.data.accessToken").value("access-token"))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<LoginRequest> captor = ArgumentCaptor.forClass(LoginRequest.class);
        then(authService).should().login(captor.capture());
        then(authService).shouldHaveNoMoreInteractions();

        assertThat(captor.getValue().getEmail()).isEqualTo(AUTH_EMAIL);
        assertThat(captor.getValue().getPassword()).isEqualTo("Password123");
    }

    @Test
    @DisplayName("AU-TC03: Refresh token thành công trả 200 và delegate RefreshTokenRequest")
    void refreshToken_Success() throws Exception {
        given(authService.refreshToken(any(RefreshTokenRequest.class))).willReturn(jwtResponse);

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REFRESH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Token refreshed"))
                .andExpect(jsonPath("$.data.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<RefreshTokenRequest> captor = ArgumentCaptor.forClass(RefreshTokenRequest.class);
        then(authService).should().refreshToken(captor.capture());
        then(authService).shouldHaveNoMoreInteractions();

        assertThat(captor.getValue().getRefreshToken()).isEqualTo("refresh-token");
    }

    @Test
    @DisplayName("AU-TC04: Quên mật khẩu trả 200, không có data và delegate email")
    void forgotPassword_Success() throws Exception {
        mockMvc.perform(post("/auth/forgot-password").param("email", AUTH_EMAIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("OTP đã được gửi đến email của bạn"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(authService).should().forgotPassword(AUTH_EMAIL);
        then(authService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("AU-TC05: Reset mật khẩu trả 200, không có data và delegate đủ tham số")
    void resetPassword_Success() throws Exception {
        mockMvc.perform(post("/auth/reset-password")
                        .param("email", AUTH_EMAIL)
                        .param("otp", "123456")
                        .param("newPassword", "NewPassword123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Mật khẩu đã được đặt lại thành công"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(authService).should().resetPassword(AUTH_EMAIL, "123456", "NewPassword123");
        then(authService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("AU-TC06: Đổi mật khẩu trả 200 và delegate principal cùng ChangePasswordRequest")
    void changePassword_Success() throws Exception {
        mockMvc.perform(put("/auth/change-password")
                        .principal(authentication())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CHANGE_PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đổi mật khẩu thành công"))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<ChangePasswordRequest> captor = ArgumentCaptor.forClass(ChangePasswordRequest.class);
        then(authService).should().changePassword(eq(AUTH_EMAIL), captor.capture());
        then(authService).shouldHaveNoMoreInteractions();

        assertThat(captor.getValue().getCurrentPassword()).isEqualTo("OldPassword123");
        assertThat(captor.getValue().getNewPassword()).isEqualTo("NewPassword123");
    }

    @Test
    @DisplayName("AU-TC07: Đăng xuất trả 200 và delegate email cùng refresh token")
    void logout_Success() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .principal(authentication())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REFRESH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Đăng xuất thành công"))
                .andExpect(jsonPath("$.timestamp").exists());

        then(authService).should().logout(AUTH_EMAIL, "refresh-token");
        then(authService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("AU-TC08: Lấy profile trả 200 với dữ liệu UserResponse")
    void getProfile_Success() throws Exception {
        given(authService.getProfile(AUTH_EMAIL)).willReturn(userResponse);

        mockMvc.perform(get("/auth/profile").principal(authentication()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Thành công"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.email").value(AUTH_EMAIL))
                .andExpect(jsonPath("$.timestamp").exists());

        then(authService).should().getProfile(AUTH_EMAIL);
        then(authService).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("AU-TC09: Cập nhật profile trả 200 và delegate UpdateProfileRequest")
    void updateProfile_Success() throws Exception {
        given(authService.updateProfile(eq(AUTH_EMAIL), any(UpdateProfileRequest.class)))
                .willReturn(userResponse);

        mockMvc.perform(put("/auth/profile")
                        .principal(authentication())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_UPDATE_PROFILE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Cập nhật thành công"))
                .andExpect(jsonPath("$.data.fullName").value("Nguyen Van Test"))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<UpdateProfileRequest> captor = ArgumentCaptor.forClass(UpdateProfileRequest.class);
        then(authService).should().updateProfile(eq(AUTH_EMAIL), captor.capture());
        then(authService).shouldHaveNoMoreInteractions();

        assertThat(captor.getValue().getFullName()).isEqualTo("Nguyen Van Test");
        assertThat(captor.getValue().getPhone()).isEqualTo("0901234567");
        assertThat(captor.getValue().getAvatarUrl()).isEqualTo("https://cdn.speed.vn/avatar.png");
    }

    @Test
    @DisplayName("AU-TC10: Email đã tồn tại trả 409 với message của DuplicateResourceException")
    void register_DuplicateEmail() throws Exception {
        given(authService.register(any(RegisterRequest.class)))
                .willThrow(new DuplicateResourceException("Email đã được sử dụng: test@speed.vn"));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REGISTER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Email đã được sử dụng: test@speed.vn"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<RegisterRequest> captor = ArgumentCaptor.forClass(RegisterRequest.class);
        then(authService).should().register(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo(AUTH_EMAIL);
    }

    @Test
    @DisplayName("AU-TC11: Sai mật khẩu trả 401 với message cố định")
    void login_BadCredentials() throws Exception {
        given(authService.login(any(LoginRequest.class)))
                .willThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_LOGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Email hoặc mật khẩu không chính xác"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<LoginRequest> captor = ArgumentCaptor.forClass(LoginRequest.class);
        then(authService).should().login(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo(AUTH_EMAIL);
    }

    @Test
    @DisplayName("AU-TC12: Refresh token không hợp lệ trả 401 với message service")
    void refreshToken_Unauthorized() throws Exception {
        given(authService.refreshToken(any(RefreshTokenRequest.class)))
                .willThrow(new UnauthorizedException("Refresh token không hợp lệ"));

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REFRESH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Refresh token không hợp lệ"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<RefreshTokenRequest> captor = ArgumentCaptor.forClass(RefreshTokenRequest.class);
        then(authService).should().refreshToken(captor.capture());
        assertThat(captor.getValue().getRefreshToken()).isEqualTo("refresh-token");
    }

    @Test
    @DisplayName("AU-TC13: Lỗi không xác định trả 500 với message hệ thống")
    void register_UnexpectedError() throws Exception {
        given(authService.register(any(RegisterRequest.class)))
                .willThrow(new RuntimeException("boom"));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REGISTER))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau."))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<RegisterRequest> captor = ArgumentCaptor.forClass(RegisterRequest.class);
        then(authService).should().register(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo(AUTH_EMAIL);
    }

    @Test
    @DisplayName("AU-TC14: Mật khẩu mới quá ngắn trả 400 và không gọi service")
    void changePassword_InvalidNewPassword() throws Exception {
        mockMvc.perform(put("/auth/change-password")
                        .principal(authentication())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(INVALID_CHANGE_PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.errors.newPassword").value("Mật khẩu mới phải từ 6 đến 100 ký tự"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.timestamp").exists());

        then(authService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("AU-TC15: Cập nhật profile với body rỗng vẫn delegate các trường null")
    void updateProfile_EmptyBody() throws Exception {
        given(authService.updateProfile(eq(AUTH_EMAIL), any(UpdateProfileRequest.class)))
                .willReturn(userResponse);

        mockMvc.perform(put("/auth/profile")
                        .principal(authentication())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Cập nhật thành công"))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.timestamp").exists());

        ArgumentCaptor<UpdateProfileRequest> captor = ArgumentCaptor.forClass(UpdateProfileRequest.class);
        then(authService).should().updateProfile(eq(AUTH_EMAIL), captor.capture());
        then(authService).shouldHaveNoMoreInteractions();

        assertThat(captor.getValue().getFullName()).isNull();
        assertThat(captor.getValue().getPhone()).isNull();
        assertThat(captor.getValue().getAvatarUrl()).isNull();
    }
}
