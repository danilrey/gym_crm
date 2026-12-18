package com.author.crm.infrastructure.security.service;

import com.author.crm.application.security.BruteForceProtector;
import com.author.crm.domain.dao.UserDao;
import com.author.crm.domain.model.User;
import com.author.crm.domain.model.UserRole;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CrmUserDetailsService implements UserDetailsService {
    private static final String USER_NOT_FOUND_TEMPLATE = "User not found: %s";
    private static final String ACCOUNT_LOCKED_TEMPLATE = "User account is temporarily locked: %s";

    private final UserDao userDao;
    private final BruteForceProtector bruteForceProtector;

    public CrmUserDetailsService(UserDao userDao, BruteForceProtector bruteForceProtector) {
        this.userDao = userDao;
        this.bruteForceProtector = bruteForceProtector;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        if (bruteForceProtector.isBlocked(username)) {
            throw new LockedException(ACCOUNT_LOCKED_TEMPLATE.formatted(username));
        }

        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(USER_NOT_FOUND_TEMPLATE.formatted(username)));

        List<GrantedAuthority> authorities = resolveAuthorities(username);

        return org.springframework.security.core.userdetails.User.withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities(authorities)
                .accountLocked(false)
                .disabled(false)
                .build();
    }

    private List<GrantedAuthority> resolveAuthorities(String username) {
        List<GrantedAuthority> authorities = new ArrayList<>();

        if (userDao.findTraineeUserByUsername(username).isPresent()) {
            authorities.add(new SimpleGrantedAuthority(UserRole.TRAINEE.getAuthority()));
        }

        if (userDao.findTrainerUserByUsername(username).isPresent()) {
            authorities.add(new SimpleGrantedAuthority(UserRole.TRAINER.getAuthority()));
        }

        return authorities;
    }
}
