package com.author.crm.infrastructure.security.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class JwtLogoutSuccessHandler implements LogoutSuccessHandler {
    private static final String INVALID_CREDENTIALS_DETAIL = "Invalid or missing credentials";

    private final RestSecurityEntryPoint entryPoint;

    public JwtLogoutSuccessHandler(RestSecurityEntryPoint entryPoint) {
        this.entryPoint = entryPoint;
    }

    @Override
    public void onLogoutSuccess(HttpServletRequest request,
                                HttpServletResponse response,
                                Authentication authentication) throws IOException {
        if (authentication == null) {
            entryPoint.commence(request, response,
                    new InsufficientAuthenticationException(INVALID_CREDENTIALS_DETAIL));

            return;
        }

        response.setStatus(HttpStatus.OK.value());
    }
}
