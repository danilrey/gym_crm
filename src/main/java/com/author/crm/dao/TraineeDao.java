package com.author.crm.dao;

import com.author.crm.model.Trainee;

import java.util.Optional;

public interface TraineeDao extends CrudDao<Trainee> {
    boolean update(Trainee trainee);

    boolean deleteById(Long id);

    boolean deleteByUsername(String username);

    Optional<Trainee> findByUsername(String username);
}
