package com.author.crm.application.service;

import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.Trainer;

import java.util.List;

public interface TraineeService {
    Trainee create(Trainee trainee);

    Trainee update(Trainee trainee);

    Trainee updateByUsername(String username, Trainee trainee);

    void delete(Long id);

    void deleteByUsername(String username);

    Trainee select(Long id);

    Trainee selectByUsername(String username);

    void addTrainerIfMissing(Trainee trainee, Trainer trainer);

    List<Trainee> selectAll();

    List<Trainer> updateTraineeTrainersList(String traineeUsername, List<String> trainerUsernames);
}
