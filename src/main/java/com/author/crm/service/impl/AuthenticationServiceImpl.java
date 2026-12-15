package com.author.crm.service.impl;

import com.author.crm.dao.UserDao;
import com.author.crm.exception.AuthenticationException;
import com.author.crm.model.Credentials;
import com.author.crm.model.User;
import com.author.crm.service.AuthenticationService;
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
        requireMatch(credentials, userDao::findByUsername, ROLE_USER);
    }

    @Override
    public void validateTraineeCredentials(Credentials credentials) {
        requireMatch(credentials, userDao::findTraineeUserByUsername, ROLE_TRAINEE);
    }

    @Override
    public void validateTrainerCredentials(Credentials credentials) {
        requireMatch(credentials, userDao::findTrainerUserByUsername, ROLE_TRAINER);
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
            LOG.debug("Successful authentication for {}: {}", role, username);
        } else {
            LOG.warn("Failed authentication attempt for {}: {}", role, username);
        }
        
        return matches;
    }

    private void requireMatch(Credentials credentials, Function<String, Optional<User>> lookup, String role) {
        if (!matches(credentials, lookup, role)) {
            String username = credentials == null ? null : credentials.username();

            throw new AuthenticationException(INVALID_CREDENTIALS_TEMPLATE.formatted(role, username));
        }
    }
}
