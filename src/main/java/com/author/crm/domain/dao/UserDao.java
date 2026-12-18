package com.author.crm.domain.dao;

import com.author.crm.domain.model.User;
import com.author.crm.domain.model.UserWithRole;

import java.util.Optional;

public interface UserDao extends CrudDao<User> {
    User update(User user);

    Optional<User> findByUsername(String username);

    Optional<UserWithRole> findUserWithRoleByUsername(String username);

    Optional<User> findTraineeUserByUsername(String username);

    Optional<User> findTrainerUserByUsername(String username);

    boolean existsByUsername(String username);
}
