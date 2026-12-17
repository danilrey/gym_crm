package com.author.crm.application.security;

public interface BruteForceProtector {
    boolean isBlocked(String username);

    void recordFailure(String username);

    void recordSuccess(String username);
}
