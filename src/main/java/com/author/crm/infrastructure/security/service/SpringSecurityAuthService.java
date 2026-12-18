package com.author.crm.infrastructure.security.service;

import com.author.crm.application.security.BruteForceProtector;
import com.author.crm.application.security.JwtTokenProvider;
import com.author.crm.application.security.AuthenticationService;
import com.author.crm.domain.exception.AccountLockedException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SpringSecurityAuthService implements AuthenticationService {
    private static final Logger LOG = LoggerFactory.getLogger(SpringSecurityAuthService.class);
    private static final String INVALID_CREDENTIALS_DETAIL = "Invalid or missing credentials";
    private static final String ACCOUNT_LOCKED_DETAIL =
            "User account is temporarily locked due to too many failed login attempts";

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final BruteForceProtector bruteForceProtector;

    public SpringSecurityAuthService(AuthenticationManager authenticationManager,
                                     JwtTokenProvider jwtTokenProvider,
                                     BruteForceProtector bruteForceProtector) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.bruteForceProtector = bruteForceProtector;
    }

    @Override
    public String authenticate(String username, String password) {
        if (bruteForceProtector.isBlocked(username)) {
            LOG.warn("Blocked login attempt for locked user: {}", username);

            throw new AccountLockedException(ACCOUNT_LOCKED_DETAIL);
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, password));

            bruteForceProtector.recordSuccess(username);

            List<String> roles = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .toList();

            LOG.debug("Successful login for user: {}", authentication.getName());

            return jwtTokenProvider.generateToken(authentication.getName(), roles);
        } catch (LockedException exception) {
            LOG.warn("Blocked login attempt for locked user: {}", username);

            throw new AccountLockedException(ACCOUNT_LOCKED_DETAIL);
        } catch (org.springframework.security.core.AuthenticationException exception) {
            bruteForceProtector.recordFailure(username);
            LOG.warn("Failed login attempt for user: {}", username);

            throw new AuthenticationException(INVALID_CREDENTIALS_DETAIL);
        }
    }

    @Override
    public String issueToken(String username, UserRole role) {
        return jwtTokenProvider.generateToken(username, List.of(role.getAuthority()));
    }
}
