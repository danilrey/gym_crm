package com.author.crm.infrastructure.security.filter;

import com.author.crm.application.security.BruteForceProtector;
import com.author.crm.application.security.JwtClaims;
import com.author.crm.application.security.JwtTokenProvider;
import com.author.crm.application.security.TokenRevocationService;
import com.author.crm.domain.model.UserRole;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {
    private static final String TOKEN = "valid.jwt.token";
    private static final String BEARER_HEADER = "Bearer " + TOKEN;
    private static final String TOKEN_ID = "jti-123";
    private static final String USERNAME = "Ada.Smith";
    private static final Instant EXPIRES_AT = Instant.parse("2026-06-15T12:00:00Z");

    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private TokenRevocationService tokenRevocationService;
    @Mock
    private BruteForceProtector bruteForceProtector;
    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new JwtAuthenticationFilter(jwtTokenProvider, tokenRevocationService, bruteForceProtector);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesFromJwtClaimsWithoutDatabaseLookup() throws Exception {
        MockHttpServletRequest request = requestWithBearer();
        MockHttpServletResponse response = new MockHttpServletResponse();
        JwtClaims claims = new JwtClaims(TOKEN_ID, USERNAME, List.of(UserRole.TRAINEE.getAuthority()), EXPIRES_AT);

        when(jwtTokenProvider.parseToken(TOKEN)).thenReturn(Optional.of(claims));
        when(tokenRevocationService.isRevoked(TOKEN_ID)).thenReturn(false);
        when(bruteForceProtector.isBlocked(USERNAME)).thenReturn(false);

        filter.doFilter(request, response, filterChain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(USERNAME, authentication.getName());
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        assertEquals(Set.of(UserRole.TRAINEE.getAuthority()), authorities);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void skipsAuthenticationWhenTokenIsRevoked() throws Exception {
        MockHttpServletRequest request = requestWithBearer();
        MockHttpServletResponse response = new MockHttpServletResponse();
        JwtClaims claims = new JwtClaims(TOKEN_ID, USERNAME, List.of(UserRole.TRAINEE.getAuthority()), EXPIRES_AT);

        when(jwtTokenProvider.parseToken(TOKEN)).thenReturn(Optional.of(claims));
        when(tokenRevocationService.isRevoked(TOKEN_ID)).thenReturn(true);

        filter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(bruteForceProtector);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void skipsAuthenticationWhenUserIsBlocked() throws Exception {
        MockHttpServletRequest request = requestWithBearer();
        MockHttpServletResponse response = new MockHttpServletResponse();
        JwtClaims claims = new JwtClaims(TOKEN_ID, USERNAME, List.of(UserRole.TRAINER.getAuthority()), EXPIRES_AT);

        when(jwtTokenProvider.parseToken(TOKEN)).thenReturn(Optional.of(claims));
        when(tokenRevocationService.isRevoked(TOKEN_ID)).thenReturn(false);
        when(bruteForceProtector.isBlocked(USERNAME)).thenReturn(true);

        filter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void skipsAuthenticationWhenAuthorizationHeaderMissing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtTokenProvider, tokenRevocationService, bruteForceProtector);
        verify(filterChain).doFilter(request, response);
    }

    private static MockHttpServletRequest requestWithBearer() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, BEARER_HEADER);

        return request;
    }
}
