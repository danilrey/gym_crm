package com.author.crm.service;

import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;

import java.util.List;

public interface TraineeService {
    Trainee create(Trainee trainee);

    Trainee update(Trainee trainee);

    Trainee updateByUsername(String username, Trainee trainee);

    void delete(Long id);

    void deleteByUsername(String username);

    Trainee select(Long id);

    Trainee selectByUsername(String username);

    Trainee getExistingTrainee(Trainee reference);

    void addTrainerIfMissing(Trainee trainee, Trainer trainer);

    List<Trainee> selectAll();

    boolean changePassword(String username, String oldPassword, String newPassword);

    boolean activateDeactivate(String username, boolean active);

    List<Trainer> updateTraineeTrainersList(String traineeUsername, List<String> trainerUsernames);
}
