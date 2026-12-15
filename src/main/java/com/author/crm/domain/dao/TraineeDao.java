package com.author.crm.domain.dao;

import com.author.crm.domain.model.Trainee;

import java.util.Optional;

public interface TraineeDao extends CrudDao<Trainee> {
    void update(Trainee trainee);

    boolean deleteById(Long id);

    boolean deleteByUsername(String username);

    Optional<Trainee> findByUsername(String username);
}
