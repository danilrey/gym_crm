package com.author.crm.application.service.impl;

import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.User;
import com.author.crm.application.service.AuthenticationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.function.Function;

@Service
@Transactional(readOnly = true)
public class AuthenticationServiceImpl implements AuthenticationService {
    private static final Logger LOG = LoggerFactory.getLogger(AuthenticationServiceImpl.class);
    private static final String ROLE_USER = "user";
    private static final String ROLE_TRAINEE = "trainee";
    private static final String ROLE_TRAINER = "trainer";
    private static final String INVALID_CREDENTIALS_TEMPLATE = "Invalid %s credentials for username: %s";
    private static final String ROLE_REQUIRED_TEMPLATE = "Access denied: %s profile required for username: %s";

    private final UserDao userDao;

    @Autowired
    public AuthenticationServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public boolean authenticate(Credentials credentials) {
        return matches(credentials, userDao::findByUsername, ROLE_USER);
    }

    @Override
    public boolean authenticateTrainee(Credentials credentials) {
        return matches(credentials, userDao::findTraineeUserByUsername, ROLE_TRAINEE);
    }

    @Override
    public boolean authenticateTrainer(Credentials credentials) {
        return matches(credentials, userDao::findTrainerUserByUsername, ROLE_TRAINER);
    }

    @Override
    public void validateCredentials(Credentials credentials) {
        requireMatch(credentials, userDao::findByUsername);
    }

    @Override
    public void validateTraineeCredentials(Credentials credentials) {
        requireRoleMatch(credentials, userDao::findTraineeUserByUsername, ROLE_TRAINEE);
    }

    @Override
    public void validateTrainerCredentials(Credentials credentials) {
        requireRoleMatch(credentials, userDao::findTrainerUserByUsername, ROLE_TRAINER);
    }

    private boolean matches(Credentials credentials, Function<String, Optional<User>> lookup, String role) {
        if (credentials == null) {
            LOG.warn("Failed authentication attempt for {}: credentials are null", role);

            return false;
        }

        String username = credentials.username();
        String password = credentials.password();
        boolean matches = username != null && password != null
                && lookup.apply(username).map(User::getPassword).filter(password::equals).isPresent();

        if (matches) {
            successfulLog(role, username);
        } else {
            unsuccessfulLog(role, username);
        }

        return matches;
    }

    private void requireMatch(Credentials credentials, Function<String, Optional<User>> lookup) {
        if (!matches(credentials, lookup, ROLE_USER)) {
            String username = credentials == null ? null : credentials.username();

            throw new AuthenticationException(INVALID_CREDENTIALS_TEMPLATE.formatted(AuthenticationServiceImpl.ROLE_USER, username));
        }
    }

    private void requireRoleMatch(Credentials credentials, Function<String, Optional<User>> lookup, String role) {
        if (credentials == null || credentials.username() == null || credentials.password() == null) {
            LOG.warn("Failed authentication attempt for {}: credentials are missing", role);

            throw new AuthenticationException(INVALID_CREDENTIALS_TEMPLATE.formatted(role,
                    credentials == null ? null : credentials.username()));
        }

        String password = credentials.password();
        String username = credentials.username();
        Optional<User> matchedRoleUser = lookup.apply(username);

        if (matchedRoleUser.isPresent()) {
            if (password.equals(matchedRoleUser.get().getPassword())) {
                successfulLog(role, username);

                return;
            }
            unsuccessfulLog(role, username);

            throw new AuthenticationException(INVALID_CREDENTIALS_TEMPLATE.formatted(role, username));
        }

        if (matches(credentials, userDao::findByUsername, ROLE_USER)) {
            LOG.warn("Access denied for user {}: {} role required", username, role);

            throw new AccessDeniedException(ROLE_REQUIRED_TEMPLATE.formatted(role, username));
        }

        throw new AuthenticationException(INVALID_CREDENTIALS_TEMPLATE.formatted(role, username));
    }

    private void successfulLog(String role, String username) {
        LOG.debug("Successful authentication for {}: {}", role, username);
    }

    private void unsuccessfulLog(String role, String username) {
        LOG.warn("Failed authentication attempt for {}: {}", role, username);
    }
}
