package com.author.crm.application.service.impl;

import com.author.crm.domain.dao.UserDao;
import com.author.crm.application.util.CredentialGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.function.Function;

@Component
public class UsernameGenerator {
    private final UserDao userDao;

    @Autowired
    public UsernameGenerator(UserDao userDao) {
        this.userDao = userDao;
    }

    public <T> T createWithUniqueUsername(String firstName, String lastName, Function<String, T> creator) {
        String username = CredentialGenerator.username(firstName, lastName, userDao::existsByUsername);

        return creator.apply(username);
    }
}
