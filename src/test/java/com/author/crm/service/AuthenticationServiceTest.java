package com.author.crm.service;

import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.User;
import com.author.crm.application.service.AuthenticationService;
import com.author.crm.application.service.impl.AuthenticationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String USERNAME = "John.Doe";
    private static final String PASSWORD = "secret123";
    private static final String WRONG_PASSWORD = "wrongPass";
    private static final String UNKNOWN_USERNAME = "Unknown";
    private static final String TRAINEE_FIRST_NAME = "Trainee";
    private static final String PROFILE_LAST_NAME = "User";
    private static final String TRAINEE_USERNAME = "Trainee.User";
    private static final String TRAINEE_PASSWORD = "traineePass";
    private static final String TRAINER_FIRST_NAME = "Trainer";
    private static final String TRAINER_USERNAME = "Trainer.User";
    private static final String TRAINER_PASSWORD = "trainerPass";
    private static final String INVALID_PASSWORD = "bad";
    private static final String MISSING_USERNAME = "Nobody";
    private static final String PROFILE_PASSWORD = "pass";
    private static final String WRONG_PROFILE_PASSWORD = "wrong";

    @Mock
    private UserDao userDao;
    private AuthenticationService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthenticationServiceImpl(userDao);
    }

    @Test
    void authenticateUserMatchesCredentials() {
        User user = new User(FIRST_NAME, LAST_NAME, USERNAME, PASSWORD, true);
        when(userDao.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        boolean matches = authService.authenticate(new Credentials(USERNAME, PASSWORD));
        boolean wrongPasswordMatches = authService.authenticate(new Credentials(USERNAME, WRONG_PASSWORD));
        boolean unknownUsernameMatches = authService.authenticate(new Credentials(UNKNOWN_USERNAME, PASSWORD));
        boolean nullUsernameMatches = authService.authenticate(new Credentials(null, PASSWORD));
        boolean nullPasswordMatches = authService.authenticate(new Credentials(USERNAME, null));

        assertTrue(matches);
        assertFalse(wrongPasswordMatches);
        assertFalse(unknownUsernameMatches);
        assertFalse(nullUsernameMatches);
        assertFalse(nullPasswordMatches);
    }

    @Test
    void authenticateTraineeMatchesCredentials() {
        User traineeUser = new User(TRAINEE_FIRST_NAME, PROFILE_LAST_NAME, TRAINEE_USERNAME, TRAINEE_PASSWORD, true);
        when(userDao.findTraineeUserByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(traineeUser));

        boolean matches = authService.authenticateTrainee(new Credentials(TRAINEE_USERNAME, TRAINEE_PASSWORD));
        boolean wrongPasswordMatches = authService.authenticateTrainee(new Credentials(TRAINEE_USERNAME, WRONG_PASSWORD));
        boolean unknownUsernameMatches = authService.authenticateTrainee(new Credentials(UNKNOWN_USERNAME, TRAINEE_PASSWORD));

        assertTrue(matches);
        assertFalse(wrongPasswordMatches);
        assertFalse(unknownUsernameMatches);
    }

    @Test
    void authenticateTrainerMatchesCredentials() {
        User trainerUser = new User(TRAINER_FIRST_NAME, PROFILE_LAST_NAME, TRAINER_USERNAME, TRAINER_PASSWORD, true);
        when(userDao.findTrainerUserByUsername(TRAINER_USERNAME)).thenReturn(Optional.of(trainerUser));

        boolean matches = authService.authenticateTrainer(new Credentials(TRAINER_USERNAME, TRAINER_PASSWORD));
        boolean wrongPasswordMatches = authService.authenticateTrainer(new Credentials(TRAINER_USERNAME, WRONG_PASSWORD));
        boolean unknownUsernameMatches = authService.authenticateTrainer(new Credentials(UNKNOWN_USERNAME, TRAINER_PASSWORD));

        assertTrue(matches);
        assertFalse(wrongPasswordMatches);
        assertFalse(unknownUsernameMatches);
    }

    @Test
    void validateCredentialsThrowsWhenInvalid() {
        User user = new User(FIRST_NAME, LAST_NAME, USERNAME, PASSWORD, true);
        when(userDao.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> authService.validateCredentials(new Credentials(USERNAME, PASSWORD)));
        assertThrows(AuthenticationException.class, () -> authService.validateCredentials(new Credentials(USERNAME, INVALID_PASSWORD)));
        assertThrows(AuthenticationException.class, () -> authService.validateCredentials(new Credentials(MISSING_USERNAME, PROFILE_PASSWORD)));
    }

    @Test
    void validateTraineeCredentialsThrowsWhenInvalid() {
        User traineeUser = new User(TRAINEE_FIRST_NAME, PROFILE_LAST_NAME, TRAINEE_USERNAME, PROFILE_PASSWORD, true);
        when(userDao.findTraineeUserByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(traineeUser));

        assertDoesNotThrow(() -> authService.validateTraineeCredentials(new Credentials(TRAINEE_USERNAME, PROFILE_PASSWORD)));
        assertThrows(AuthenticationException.class, () -> authService.validateTraineeCredentials(new Credentials(TRAINEE_USERNAME, WRONG_PROFILE_PASSWORD)));
    }

    @Test
    void validateTrainerCredentialsThrowsWhenInvalid() {
        User trainerUser = new User(TRAINER_FIRST_NAME, PROFILE_LAST_NAME, TRAINER_USERNAME, PROFILE_PASSWORD, true);
        when(userDao.findTrainerUserByUsername(TRAINER_USERNAME)).thenReturn(Optional.of(trainerUser));

        assertDoesNotThrow(() -> authService.validateTrainerCredentials(new Credentials(TRAINER_USERNAME, PROFILE_PASSWORD)));
        assertThrows(AuthenticationException.class, () -> authService.validateTrainerCredentials(new Credentials(TRAINER_USERNAME, WRONG_PROFILE_PASSWORD)));
    }

    @Test
    void validateRoleCredentialsThrowsAccessDeniedForAuthenticatedUserOfOtherRole() {
        User trainerUser = new User(TRAINER_FIRST_NAME, PROFILE_LAST_NAME, TRAINER_USERNAME, PROFILE_PASSWORD, true);
        User traineeUser = new User(TRAINEE_FIRST_NAME, PROFILE_LAST_NAME, TRAINEE_USERNAME, PROFILE_PASSWORD, true);
        when(userDao.findTraineeUserByUsername(TRAINER_USERNAME)).thenReturn(Optional.empty());
        when(userDao.findByUsername(TRAINER_USERNAME)).thenReturn(Optional.of(trainerUser));
        when(userDao.findTrainerUserByUsername(TRAINEE_USERNAME)).thenReturn(Optional.empty());
        when(userDao.findByUsername(TRAINEE_USERNAME)).thenReturn(Optional.of(traineeUser));

        assertThrows(AccessDeniedException.class,
                () -> authService.validateTraineeCredentials(new Credentials(TRAINER_USERNAME, PROFILE_PASSWORD)));
        assertThrows(AccessDeniedException.class,
                () -> authService.validateTrainerCredentials(new Credentials(TRAINEE_USERNAME, PROFILE_PASSWORD)));
        assertThrows(AuthenticationException.class,
                () -> authService.validateTraineeCredentials(new Credentials(TRAINER_USERNAME, WRONG_PROFILE_PASSWORD)));
    }
}
