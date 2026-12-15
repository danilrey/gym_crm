package com.author.crm.service;

import com.author.crm.domain.dao.UserDao;
import com.author.crm.application.service.impl.UsernameGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsernameGeneratorTest {
    private static final String AVAILABLE_FIRST_NAME = "Alex";
    private static final String AVAILABLE_LAST_NAME = "Jones";
    private static final String AVAILABLE_USERNAME = "Alex.Jones";
    private static final String COLLIDING_FIRST_NAME = "Sam";
    private static final String COLLIDING_LAST_NAME = "Lee";
    private static final String FIRST_COLLIDING_USERNAME = "Sam.Lee";
    private static final String FIRST_SUFFIXED_USERNAME = "Sam.Lee1";
    private static final String EXPECTED_SUFFIXED_USERNAME = "Sam.Lee2";

    @Mock
    private UserDao userDao;
    private UsernameGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new UsernameGenerator(userDao);
    }

    @Test
    void createsWithAvailableUsername() {
        String username = generator.createWithUniqueUsername(AVAILABLE_FIRST_NAME, AVAILABLE_LAST_NAME, value -> value);

        assertEquals(AVAILABLE_USERNAME, username);
    }

    @Test
    void appendsSuffixUntilUsernameIsAvailable() {
        when(userDao.existsByUsername(FIRST_COLLIDING_USERNAME)).thenReturn(true);
        when(userDao.existsByUsername(FIRST_SUFFIXED_USERNAME)).thenReturn(true);

        String username = generator.createWithUniqueUsername(COLLIDING_FIRST_NAME, COLLIDING_LAST_NAME, value -> value);

        assertEquals(EXPECTED_SUFFIXED_USERNAME, username);
        verify(userDao).existsByUsername(FIRST_COLLIDING_USERNAME);
        verify(userDao).existsByUsername(FIRST_SUFFIXED_USERNAME);
        verify(userDao).existsByUsername(EXPECTED_SUFFIXED_USERNAME);
    }
}
