package com.author.crm.infrastructure.security.jwt;

import com.author.crm.application.security.TokenRevocationService;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class InMemoryTokenRevocationService implements TokenRevocationService {
    private final Clock clock;
    private final ConcurrentMap<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    public InMemoryTokenRevocationService(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void revoke(String tokenId, Instant expiresAt) {
        if (tokenId == null || tokenId.isBlank() || expiresAt == null) {
            return;
        }

        Instant now = clock.instant();
        evictExpired(now);

        if (expiresAt.isAfter(now)) {
            revokedTokens.put(tokenId, expiresAt);
        }
    }

    @Override
    public boolean isRevoked(String tokenId) {
        if (tokenId == null || tokenId.isBlank()) {
            return false;
        }

        Instant expiresAt = revokedTokens.get(tokenId);
        if (expiresAt == null) {
            return false;
        }

        if (!expiresAt.isAfter(clock.instant())) {
            revokedTokens.remove(tokenId, expiresAt);

            return false;
        }

        return true;
    }

    private void evictExpired(Instant now) {
        revokedTokens.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
    }
}
