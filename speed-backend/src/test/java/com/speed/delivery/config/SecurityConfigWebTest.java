package com.speed.delivery.config;

import com.speed.delivery.security.CustomUserDetailsService;
import com.speed.delivery.security.JwtAuthenticationFilter;
import com.speed.delivery.security.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = SecurityConfigWebTest.ProbeController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class))
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, SecurityConfigWebTest.ProbeController.class})
@ActiveProfiles("test")
@DisplayName("SecurityConfig web slice tests")
class SecurityConfigWebTest {

    private static final String ALLOWED_ORIGIN = "http://localhost:5173";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    private static UsernamePasswordAuthenticationToken authenticationWith(String role) {
        return new UsernamePasswordAuthenticationToken(
                "test@speed.vn", null, List.of(new SimpleGrantedAuthority(role)));
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-01: /auth/ping public không cần auth")
    void authPath_IsPublic() throws Exception {
        mockMvc.perform(get("/auth/ping"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-02: /swagger-ui/** public không cần auth")
    void swaggerUiPath_IsPublic() throws Exception {
        mockMvc.perform(get("/swagger-ui/probe"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-03: /v3/api-docs/** public không cần auth")
    void apiDocsPath_IsPublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs/probe"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-04: /swagger-ui.html public không cần auth")
    void swaggerUiHtml_IsPublic() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-05: Preflight OPTIONS từ origin allowed trả CORS header")
    void preflightOptions_AllowedOrigin() throws Exception {
        mockMvc.perform(options("/admin/probe")
                        .header(HttpHeaders.ORIGIN, ALLOWED_ORIGIN)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ALLOWED_ORIGIN));
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-06: /admin/** cho phép ROLE_ADMIN")
    void adminPath_WithAdminRole() throws Exception {
        mockMvc.perform(get("/admin/probe").with(authentication(authenticationWith("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-07: /drivers/** cho phép ROLE_DRIVER")
    void driverPath_WithDriverRole() throws Exception {
        mockMvc.perform(get("/drivers/probe").with(authentication(authenticationWith("ROLE_DRIVER"))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-08: /customers/** cho phép ROLE_CUSTOMER")
    void customerPath_WithCustomerRole() throws Exception {
        mockMvc.perform(get("/customers/probe").with(authentication(authenticationWith("ROLE_CUSTOMER"))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-09: POST authenticated không cần CSRF")
    void postRequest_CsrfDisabled() throws Exception {
        mockMvc.perform(post("/orders/probe").with(authentication(authenticationWith("ROLE_CUSTOMER"))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-CFG-WEB-HP-10: Bearer token hợp lệ tạo auth và session stateless")
    void bearerToken_AuthenticatesStatelessly() throws Exception {
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("driver@speed.vn")
                .password("ignored")
                .authorities(new SimpleGrantedAuthority("ROLE_DRIVER"))
                .build();
        given(jwtTokenProvider.validateToken("valid-token")).willReturn(true);
        given(jwtTokenProvider.getEmailFromToken("valid-token")).willReturn("driver@speed.vn");
        given(customUserDetailsService.loadUserByUsername("driver@speed.vn")).willReturn(userDetails);

        MvcResult result = mockMvc.perform(get("/drivers/probe")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid-token"))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpServletRequest request = result.getRequest();
        assertThat(request.getSession(false)).isNull();
    }

    @Test
    @DisplayName("TC-CFG-WEB-ED-01: /admin/** không auth trả 403")
    void adminPath_WithoutAuthentication() throws Exception {
        mockMvc.perform(get("/admin/probe"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-CFG-WEB-ED-02: /admin/** với ROLE_CUSTOMER trả 403")
    void adminPath_WithCustomerRole() throws Exception {
        mockMvc.perform(get("/admin/probe").with(authentication(authenticationWith("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-CFG-WEB-ED-03: /drivers/** với ROLE_ADMIN trả 403")
    void driverPath_WithAdminRole() throws Exception {
        mockMvc.perform(get("/drivers/probe").with(authentication(authenticationWith("ROLE_ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-CFG-WEB-ED-04: Origin không allowed bị CORS từ chối 403")
    void request_DisallowedOrigin() throws Exception {
        mockMvc.perform(get("/auth/ping").header(HttpHeaders.ORIGIN, "http://evil.example"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-CFG-WEB-ED-05: /orders/** không auth trả 403")
    void ordersPath_WithoutAuthentication() throws Exception {
        mockMvc.perform(get("/orders/probe"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-CFG-WEB-EX-01: Bearer token invalid bị nuốt lỗi, trả 403 không 500")
    void invalidBearerToken_ReturnsForbidden() throws Exception {
        given(jwtTokenProvider.validateToken("invalid-token"))
                .willThrow(new RuntimeException("invalid token"));

        mockMvc.perform(get("/admin/probe")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isForbidden());
    }

    @RestController
    static class ProbeController {

        @GetMapping("/auth/ping")
        String authPing() {
            return "ok";
        }

        @GetMapping("/admin/probe")
        String adminProbe() {
            return "ok";
        }

        @GetMapping("/drivers/probe")
        String driverProbe() {
            return "ok";
        }

        @GetMapping("/customers/probe")
        String customerProbe() {
            return "ok";
        }

        @GetMapping("/orders/probe")
        String ordersProbe() {
            return "ok";
        }

        @PostMapping("/orders/probe")
        String ordersPost() {
            return "ok";
        }

        @GetMapping("/swagger-ui/probe")
        String swaggerUiProbe() {
            return "ok";
        }

        @GetMapping("/v3/api-docs/probe")
        String apiDocsProbe() {
            return "ok";
        }

        @GetMapping("/swagger-ui.html")
        String swaggerUiHtml() {
            return "ok";
        }
    }
}
