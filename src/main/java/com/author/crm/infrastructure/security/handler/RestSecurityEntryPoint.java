package com.author.crm.infrastructure.security.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class RestSecurityEntryPoint implements AuthenticationEntryPoint {
    private static final String INVALID_CREDENTIALS_DETAIL = "Invalid or missing credentials";

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        ProblemDetailWriter.write(request, response, HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS_DETAIL);
    }
}
