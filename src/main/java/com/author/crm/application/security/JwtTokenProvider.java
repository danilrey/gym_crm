package com.author.crm.application.security;

import java.util.Collection;
import java.util.Optional;

public interface JwtTokenProvider {
    String generateToken(String username, Collection<String> roles);

    Optional<JwtClaims> parseToken(String token);
}
