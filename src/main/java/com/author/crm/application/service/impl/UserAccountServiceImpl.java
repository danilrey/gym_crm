package com.author.crm.application.service.impl;

import com.author.crm.application.security.PasswordHasher;
import com.author.crm.application.service.UserAccountService;
import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.User;
import com.author.crm.domain.validation.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserAccountServiceImpl implements UserAccountService {
    private static final Logger LOG = LoggerFactory.getLogger(UserAccountServiceImpl.class);
    private static final String USER_NOT_FOUND_TEMPLATE = "User not found: %s";
    private static final String INVALID_CREDENTIALS_TEMPLATE = "Invalid user credentials for username: %s";
    private static final String OLD_PASSWORD_MISMATCH_TEMPLATE = "Old password does not match for %s: %s";
    private static final String PROFILE_TYPE = "user";
    private static final String PROFILE_TYPE_DISPLAY_NAME = "User";

    private final UserDao userDao;
    private final PasswordHasher passwordHasher;

    public UserAccountServiceImpl(UserDao userDao, PasswordHasher passwordHasher) {
        this.userDao = userDao;
        this.passwordHasher = passwordHasher;
    }

    @Override
    public void changePassword(Credentials credentials, String newPassword) {
        if (credentials == null) {
            LOG.warn("Failed password change attempt: credentials are null");

            throw new AuthenticationException(INVALID_CREDENTIALS_TEMPLATE.formatted((Object) null));
        }

        String username = credentials.username();
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> {
                    LOG.warn("Failed password change attempt: user not found: {}", username);

                    return new AuthenticationException(INVALID_CREDENTIALS_TEMPLATE.formatted(username));
                });

        if (credentials.password() == null || !passwordHasher.matches(credentials.password(), user.getPassword())) {
            throw new AuthenticationException(OLD_PASSWORD_MISMATCH_TEMPLATE.formatted(PROFILE_TYPE, username));
        }
        ValidationUtils.validatePassword(newPassword);

        user.setPassword(passwordHasher.encode(newPassword));
        userDao.update(user);
        LOG.info("Password successfully changed for user: {}", username);
    }

    @Override
    public void activateDeactivate(String username, boolean active) {
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException(USER_NOT_FOUND_TEMPLATE.formatted(username)));

        ValidationUtils.validateActiveStatusChange(username, PROFILE_TYPE_DISPLAY_NAME, user.isActive(), active);
        user.setActive(active);
        userDao.update(user);
        LOG.info("Updated active status for user {} to {}", username, active);
    }
}
