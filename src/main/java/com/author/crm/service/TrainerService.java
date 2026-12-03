package com.author.crm.service;

import com.author.crm.model.Trainer;

import java.util.List;

public interface TrainerService {
    Trainer create(Trainer trainer);

    Trainer update(Trainer trainer);

    Trainer select(Long id);

    Trainer selectByUsername(String username);

    Trainer getExistingTrainer(Trainer reference);

    List<Trainer> selectAll();

    boolean changePassword(String username, String oldPassword, String newPassword);

    boolean activateDeactivate(String username, boolean active);

    List<Trainer> getUnassignedTrainersForTrainee(String traineeUsername);

    boolean matchCredentials(String username, String password);
}
