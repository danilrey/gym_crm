package com.author.crm.dao;

import com.author.crm.model.User;

import java.util.Optional;

public interface UserDao extends CrudDao<User> {
    User update(User user);

    Optional<User> findByUsername(String username);

    Optional<User> findTraineeUserByUsername(String username);

    Optional<User> findTrainerUserByUsername(String username);

    boolean existsByUsername(String username);
}
