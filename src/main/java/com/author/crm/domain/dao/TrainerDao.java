package com.author.crm.domain.dao;

import com.author.crm.domain.model.Trainer;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TrainerDao extends CrudDao<Trainer> {
    void update(Trainer trainer);

    Optional<Trainer> findByUsername(String username);

    List<Trainer> findByUsernames(Collection<String> usernames);

    List<Trainer> findUnassignedTrainersByTraineeUsername(String traineeUsername);
}
