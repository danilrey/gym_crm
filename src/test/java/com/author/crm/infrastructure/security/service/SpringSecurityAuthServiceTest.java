package com.author.crm.infrastructure.security.service;

import com.author.crm.application.security.BruteForceProtector;
import com.author.crm.application.security.JwtTokenProvider;
import com.author.crm.domain.exception.AccountLockedException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpringSecurityAuthServiceTest {
    private static final String USERNAME = "Ada.Smith";
    private static final String PASSWORD = "secretPassword";
    private static final String JWT_TOKEN = "jwt.token.value";
    private static final String BAD_CREDENTIALS = "Bad credentials";

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private BruteForceProtector bruteForceProtector;

    private SpringSecurityAuthService authService;

    @BeforeEach
    void setUp() {
        authService = new SpringSecurityAuthService(authenticationManager, jwtTokenProvider, bruteForceProtector);
    }

    @Test
    void authenticatesValidCredentialsResetsBruteForceAndReturnsJwt() {
        Authentication authenticated = UsernamePasswordAuthenticationToken.authenticated(
                USERNAME, null, List.of(new SimpleGrantedAuthority(UserRole.TRAINEE.getAuthority())));
        when(bruteForceProtector.isBlocked(USERNAME)).thenReturn(false);
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authenticated);
        when(jwtTokenProvider.generateToken(USERNAME, List.of(UserRole.TRAINEE.getAuthority()))).thenReturn(JWT_TOKEN);

        String token = authService.authenticate(USERNAME, PASSWORD);

        assertEquals(JWT_TOKEN, token);
        verify(bruteForceProtector).recordSuccess(USERNAME);
    }

    @Test
    void recordsFailureAndThrowsAuthenticationExceptionOnBadCredentials() {
        when(bruteForceProtector.isBlocked(USERNAME)).thenReturn(false);
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException(BAD_CREDENTIALS));

        assertThrows(AuthenticationException.class, () -> authService.authenticate(USERNAME, PASSWORD));

        verify(bruteForceProtector).recordFailure(USERNAME);
        verifyNoInteractions(jwtTokenProvider);
    }

    @Test
    void rejectsImmediatelyWhenAccountIsBlocked() {
        when(bruteForceProtector.isBlocked(USERNAME)).thenReturn(true);

        assertThrows(AccountLockedException.class, () -> authService.authenticate(USERNAME, PASSWORD));

        verifyNoInteractions(authenticationManager, jwtTokenProvider);
    }

    @Test
    void issueTokenGeneratesJwtWithRequestedRole() {
        when(jwtTokenProvider.generateToken(USERNAME, List.of(UserRole.TRAINER.getAuthority()))).thenReturn(JWT_TOKEN);

        assertEquals(JWT_TOKEN, authService.issueToken(USERNAME, UserRole.TRAINER));
    }
}
