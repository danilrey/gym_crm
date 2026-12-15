package com.author.crm.service;

import com.author.crm.application.service.impl.UserAccountServiceImpl;
import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.exception.ActiveStatusConflictException;
import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.exception.ValidationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAccountServiceTest {
    private static final String FIRST_NAME = "Jane";
    private static final String LAST_NAME = "Doe";
    private static final String USERNAME = "Jane.Doe";
    private static final String MISSING_USERNAME = "Missing.User";
    private static final String OLD_PASSWORD = "oldSecret";
    private static final String WRONG_OLD_PASSWORD = "wrongSecret";
    private static final String NEW_PASSWORD = "newSecret123";
    private static final String BLANK_PASSWORD = "   ";

    @Mock
    private UserDao userDao;

    private UserAccountServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserAccountServiceImpl(userDao);
    }

    @Test
    void changePasswordUpdatesUserWhenOldPasswordMatches() {
        User user = new User(1L, FIRST_NAME, LAST_NAME, USERNAME, OLD_PASSWORD, true);
        when(userDao.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        service.changePassword(new Credentials(USERNAME, OLD_PASSWORD), NEW_PASSWORD);

        assertEquals(NEW_PASSWORD, user.getPassword());
        verify(userDao).update(user);
    }

    @Test
    void changePasswordThrowsAuthenticationExceptionWhenUserMissingOrOldPasswordMismatches() {
        User user = new User(1L, FIRST_NAME, LAST_NAME, USERNAME, OLD_PASSWORD, true);
        when(userDao.findByUsername(USERNAME)).thenReturn(Optional.of(user));
        when(userDao.findByUsername(MISSING_USERNAME)).thenReturn(Optional.empty());

        assertThrows(AuthenticationException.class,
                () -> service.changePassword(null, NEW_PASSWORD));
        assertThrows(AuthenticationException.class,
                () -> service.changePassword(new Credentials(USERNAME, WRONG_OLD_PASSWORD), NEW_PASSWORD));
        assertThrows(AuthenticationException.class,
                () -> service.changePassword(new Credentials(MISSING_USERNAME, OLD_PASSWORD), NEW_PASSWORD));
        verify(userDao, never()).update(any());
    }

    @Test
    void changePasswordThrowsValidationExceptionWhenNewPasswordBlank() {
        User user = new User(1L, FIRST_NAME, LAST_NAME, USERNAME, OLD_PASSWORD, true);
        when(userDao.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        assertThrows(ValidationException.class,
                () -> service.changePassword(new Credentials(USERNAME, OLD_PASSWORD), BLANK_PASSWORD));
        verify(userDao, never()).update(any());
    }

    @Test
    void activateDeactivateUpdatesStatusAndRejectsIdempotentTransition() {
        User user = new User(1L, FIRST_NAME, LAST_NAME, USERNAME, OLD_PASSWORD, true);
        when(userDao.findByUsername(USERNAME)).thenReturn(Optional.of(user));

        service.activateDeactivate(USERNAME, false);
        assertFalse(user.isActive());
        verify(userDao).update(user);

        assertThrows(ActiveStatusConflictException.class,
                () -> service.activateDeactivate(USERNAME, false));

        service.activateDeactivate(USERNAME, true);
        assertTrue(user.isActive());
    }

    @Test
    void activateDeactivateThrowsWhenUserMissing() {
        when(userDao.findByUsername(MISSING_USERNAME)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.activateDeactivate(MISSING_USERNAME, false));
        verify(userDao, never()).update(any());
    }
}
