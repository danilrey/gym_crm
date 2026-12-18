package com.author.crm.infrastructure.security.filter;

import com.author.crm.application.security.BruteForceProtector;
import com.author.crm.application.security.JwtClaims;
import com.author.crm.application.security.JwtTokenProvider;
import com.author.crm.application.security.TokenRevocationService;
import com.author.crm.infrastructure.security.jwt.BearerTokenResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenRevocationService tokenRevocationService;
    private final BruteForceProtector bruteForceProtector;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider,
                                   TokenRevocationService tokenRevocationService,
                                   BruteForceProtector bruteForceProtector) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenRevocationService = tokenRevocationService;
        this.bruteForceProtector = bruteForceProtector;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            BearerTokenResolver.resolve(request)
                    .flatMap(jwtTokenProvider::parseToken)
                    .filter(claims -> !tokenRevocationService.isRevoked(claims.tokenId()))
                    .filter(claims -> !bruteForceProtector.isBlocked(claims.username()))
                    .ifPresent(claims -> authenticate(request, claims));
        }

        filterChain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, JwtClaims claims) {
        List<SimpleGrantedAuthority> authorities = claims.roles().stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
        UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                claims.username(),
                null,
                authorities
        );

        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
