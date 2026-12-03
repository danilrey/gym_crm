package com.author.crm.service.impl;

import com.author.crm.dao.UserDao;
import com.author.crm.exception.AuthenticationException;
import com.author.crm.model.User;
import com.author.crm.service.AuthenticationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class AuthenticationServiceImpl implements AuthenticationService {
    private static final Logger LOG = LoggerFactory.getLogger(AuthenticationServiceImpl.class);
    private static final String INVALID_TRAINEE_CREDENTIALS_TEMPLATE = "Invalid trainee credentials for username: %s";
    private static final String INVALID_TRAINER_CREDENTIALS_TEMPLATE = "Invalid trainer credentials for username: %s";
    private static final String INVALID_USER_CREDENTIALS_TEMPLATE = "Invalid user credentials for username: %s";

    private final UserDao userDao;

    @Autowired
    public AuthenticationServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public boolean authenticate(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        Optional<User> user = userDao.findByUsername(username);
        boolean matches = user.isPresent() && password.equals(user.get().getPassword());

        if (matches) {
            LOG.info("Successful authentication for user: {}", username);
        } else {
            LOG.warn("Failed authentication attempt for user: {}", username);
        }

        return matches;
    }

    @Override
    public boolean authenticateTrainee(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        Optional<User> user = userDao.findTraineeUserByUsername(username);
        boolean matches = user.isPresent() && password.equals(user.get().getPassword());

        if (matches) {
            LOG.info("Successful authentication for trainee: {}", username);
        } else {
            LOG.warn("Failed authentication attempt for trainee: {}", username);
        }

        return matches;
    }

    @Override
    public boolean authenticateTrainer(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        Optional<User> user = userDao.findTrainerUserByUsername(username);
        boolean matches = user.isPresent() && password.equals(user.get().getPassword());

        if (matches) {
            LOG.info("Successful authentication for trainer: {}", username);
        } else {
            LOG.warn("Failed authentication attempt for trainer: {}", username);
        }

        return matches;
    }

    @Override
    public void validateTraineeCredentials(String username, String password) {
        if (!authenticateTrainee(username, password)) {
            LOG.warn("Authentication failed for trainee: {}", username);

            throw new AuthenticationException(INVALID_TRAINEE_CREDENTIALS_TEMPLATE.formatted(username));
        }
    }

    @Override
    public void validateTrainerCredentials(String username, String password) {
        if (!authenticateTrainer(username, password)) {
            LOG.warn("Authentication failed for trainer: {}", username);

            throw new AuthenticationException(INVALID_TRAINER_CREDENTIALS_TEMPLATE.formatted(username));
        }
    }

    @Override
    public void validateCredentials(String username, String password) {
        if (!authenticate(username, password)) {
            LOG.warn("Authentication failed for username: {}", username);

            throw new AuthenticationException(INVALID_USER_CREDENTIALS_TEMPLATE.formatted(username));
        }
    }
}
