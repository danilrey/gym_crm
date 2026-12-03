package com.author.crm.dao;

import com.author.crm.model.Trainer;

import java.util.List;
import java.util.Optional;

public interface TrainerDao extends CrudDao<Trainer> {
    boolean update(Trainer trainer);

    Optional<Trainer> findByUsername(String username);

    List<Trainer> findUnassignedTrainersByTraineeUsername(String traineeUsername);
}
