package com.author.crm.application.service;

import com.author.crm.domain.model.Credentials;

public interface UserAccountService {
    void changePassword(Credentials credentials, String newPassword);

    void activateDeactivate(String username, boolean active);
}
