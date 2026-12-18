package com.author.crm.application.security;

import java.time.Instant;
import java.util.List;

public record JwtClaims(String tokenId, String username, List<String> roles, Instant expiresAt) {
}
