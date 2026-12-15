package com.author.crm.application.service;

import com.author.crm.domain.model.Trainer;

import java.util.List;

public interface TrainerService {
    Trainer create(Trainer trainer);

    Trainer update(Trainer trainer);

    Trainer updateByUsername(String username, Trainer trainer);

    Trainer select(Long id);

    Trainer selectByUsername(String username);

    List<Trainer> selectAll();

    List<Trainer> getUnassignedTrainersForTrainee(String traineeUsername);
}
