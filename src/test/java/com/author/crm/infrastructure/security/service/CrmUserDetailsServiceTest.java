package com.author.crm.infrastructure.security.service;

import com.author.crm.application.security.BruteForceProtector;
import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.model.User;
import com.author.crm.domain.model.UserRole;
import com.author.crm.domain.model.UserWithRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CrmUserDetailsServiceTest {
    private static final String USERNAME = "Ada.Smith";
    private static final String FIRST_NAME = "Ada";
    private static final String LAST_NAME = "Smith";
    private static final String ENCODED_PASSWORD = "$2a$10$encodedPasswordHash";

    @Mock
    private UserDao userDao;
    @Mock
    private BruteForceProtector bruteForceProtector;

    private CrmUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        userDetailsService = new CrmUserDetailsService(userDao, bruteForceProtector);
    }

    @Test
    void loadsTraineeUserDetailsInSingleQueryEvenWhenInactive() {
        User user = new User(FIRST_NAME, LAST_NAME, USERNAME, ENCODED_PASSWORD, false);
        when(bruteForceProtector.isBlocked(USERNAME)).thenReturn(false);
        when(userDao.findUserWithRoleByUsername(USERNAME))
                .thenReturn(Optional.of(new UserWithRole(user, UserRole.TRAINEE)));

        UserDetails details = userDetailsService.loadUserByUsername(USERNAME);

        assertEquals(USERNAME, details.getUsername());
        assertEquals(ENCODED_PASSWORD, details.getPassword());
        assertTrue(details.isEnabled());
        assertTrue(details.isAccountNonLocked());
        Set<String> authorities = details.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        assertEquals(Set.of(UserRole.TRAINEE.getAuthority()), authorities);
        verify(userDao).findUserWithRoleByUsername(USERNAME);
        verifyNoMoreInteractions(userDao);
    }

    @Test
    void throwsLockedExceptionWhenUserIsBlocked() {
        when(bruteForceProtector.isBlocked(USERNAME)).thenReturn(true);

        assertThrows(LockedException.class, () -> userDetailsService.loadUserByUsername(USERNAME));
        verifyNoInteractions(userDao);
    }

    @Test
    void throwsUsernameNotFoundExceptionWhenUserMissing() {
        when(bruteForceProtector.isBlocked(USERNAME)).thenReturn(false);
        when(userDao.findUserWithRoleByUsername(USERNAME)).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> userDetailsService.loadUserByUsername(USERNAME));
    }
}
