package com.author.crm.application.security;

import com.author.crm.domain.model.UserRole;

public interface AuthenticationService {
    String authenticate(String username, String password);

    String issueToken(String username, UserRole role);
}
