package com.speed.delivery.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.never;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
@DisplayName("JwtAuthenticationFilter Unit Tests")
class JwtAuthenticationFilterTest {

    private static final String TOKEN = "valid-token";
    private static final String EMAIL = "user@speed.vn";

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private CustomUserDetailsService customUserDetailsService;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        userDetails = User.withUsername(EMAIL)
                .password("encoded")
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("JWT-F-TC01: Bearer token hợp lệ thiết lập authentication đầy đủ và gọi chain")
    void doFilter_ValidBearerToken() throws Exception {
        given(jwtTokenProvider.validateToken(TOKEN)).willReturn(true);
        given(jwtTokenProvider.getEmailFromToken(TOKEN)).willReturn(EMAIL);
        given(customUserDetailsService.loadUserByUsername(EMAIL)).willReturn(userDetails);
        request.addHeader("Authorization", "Bearer " + TOKEN);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getPrincipal()).isSameAs(userDetails);
        assertThat(authentication.getCredentials()).isNull();
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");
        assertThat(authentication.getDetails()).isInstanceOf(WebAuthenticationDetails.class);
        assertThat(((WebAuthenticationDetails) authentication.getDetails()).getRemoteAddress())
                .isEqualTo(request.getRemoteAddr());

        then(jwtTokenProvider).should().validateToken(TOKEN);
        then(jwtTokenProvider).should().getEmailFromToken(TOKEN);
        then(customUserDetailsService).should().loadUserByUsername(EMAIL);
        then(filterChain).should().doFilter(request, response);
    }

    @Test
    @DisplayName("JWT-F-TC02: Thiếu header Authorization thì bỏ qua JWT và vẫn gọi chain")
    void doFilter_MissingAuthorizationHeader() throws Exception {
        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(jwtTokenProvider).shouldHaveNoInteractions();
        then(customUserDetailsService).shouldHaveNoInteractions();
        then(filterChain).should().doFilter(request, response);
    }

    @Test
    @DisplayName("JWT-F-TC03: Header sai scheme thì bỏ qua JWT và vẫn gọi chain")
    void doFilter_WrongScheme() throws Exception {
        request.addHeader("Authorization", "Token " + TOKEN);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(jwtTokenProvider).shouldHaveNoInteractions();
        then(customUserDetailsService).shouldHaveNoInteractions();
        then(filterChain).should().doFilter(request, response);
    }

    @Test
    @DisplayName("JWT-F-TC04: Bearer không có token thì bỏ qua JWT và vẫn gọi chain")
    void doFilter_EmptyBearerToken() throws Exception {
        request.addHeader("Authorization", "Bearer ");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(jwtTokenProvider).shouldHaveNoInteractions();
        then(customUserDetailsService).shouldHaveNoInteractions();
        then(filterChain).should().doFilter(request, response);
    }

    @Test
    @DisplayName("JWT-F-TC05: Token không hợp lệ thì không authentication và vẫn gọi chain")
    void doFilter_InvalidToken() throws Exception {
        given(jwtTokenProvider.validateToken("invalid-token")).willReturn(false);
        request.addHeader("Authorization", "Bearer invalid-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(jwtTokenProvider).should().validateToken("invalid-token");
        then(jwtTokenProvider).should(never()).getEmailFromToken("invalid-token");
        then(customUserDetailsService).shouldHaveNoInteractions();
        then(filterChain).should().doFilter(request, response);
    }

    @Test
    @DisplayName("JWT-F-TC06: validateToken ném exception thì filter không ném ra ngoài và vẫn gọi chain")
    void doFilter_ValidateTokenThrows() throws Exception {
        given(jwtTokenProvider.validateToken("boom-token"))
                .willThrow(new RuntimeException("JWT parse error"));
        request.addHeader("Authorization", "Bearer boom-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(jwtTokenProvider).should().validateToken("boom-token");
        then(jwtTokenProvider).should(never()).getEmailFromToken("boom-token");
        then(customUserDetailsService).shouldHaveNoInteractions();
        then(filterChain).should().doFilter(request, response);
    }

    @Test
    @DisplayName("JWT-F-TC07: getEmailFromToken ném exception thì vẫn gọi chain, không authentication")
    void doFilter_GetEmailThrows() throws Exception {
        given(jwtTokenProvider.validateToken("claims-token")).willReturn(true);
        given(jwtTokenProvider.getEmailFromToken("claims-token"))
                .willThrow(new RuntimeException("claims error"));
        request.addHeader("Authorization", "Bearer claims-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(jwtTokenProvider).should().validateToken("claims-token");
        then(jwtTokenProvider).should().getEmailFromToken("claims-token");
        then(customUserDetailsService).shouldHaveNoInteractions();
        then(filterChain).should().doFilter(request, response);
    }

    @Test
    @DisplayName("JWT-F-TC08: loadUserByUsername ném exception thì vẫn gọi chain, không authentication")
    void doFilter_LoadUserThrows() throws Exception {
        given(jwtTokenProvider.validateToken(TOKEN)).willReturn(true);
        given(jwtTokenProvider.getEmailFromToken(TOKEN)).willReturn(EMAIL);
        given(customUserDetailsService.loadUserByUsername(EMAIL))
                .willThrow(new UsernameNotFoundException("not found"));
        request.addHeader("Authorization", "Bearer " + TOKEN);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        then(jwtTokenProvider).should().validateToken(TOKEN);
        then(jwtTokenProvider).should().getEmailFromToken(TOKEN);
        then(customUserDetailsService).should().loadUserByUsername(EMAIL);
        then(filterChain).should().doFilter(request, response);
    }
}
