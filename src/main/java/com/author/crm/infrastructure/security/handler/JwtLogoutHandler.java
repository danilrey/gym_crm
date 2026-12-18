package com.author.crm.infrastructure.security.handler;

import com.author.crm.application.security.JwtTokenProvider;
import com.author.crm.application.security.TokenRevocationService;
import com.author.crm.infrastructure.security.jwt.BearerTokenResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

@Component
public class JwtLogoutHandler implements LogoutHandler {
    private static final Logger LOG = LoggerFactory.getLogger(JwtLogoutHandler.class);

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenRevocationService tokenRevocationService;

    public JwtLogoutHandler(JwtTokenProvider jwtTokenProvider,
                            TokenRevocationService tokenRevocationService) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenRevocationService = tokenRevocationService;
    }

    @Override
    public void logout(HttpServletRequest request,
                       HttpServletResponse response,
                       Authentication authentication) {
        BearerTokenResolver.resolve(request)
                .flatMap(jwtTokenProvider::parseToken)
                .ifPresent(claims -> {
                    tokenRevocationService.revoke(claims.tokenId(), claims.expiresAt());
                    LOG.info("Logged out and revoked token for user: {}", claims.username());
                });

        SecurityContextHolder.clearContext();
    }
}
