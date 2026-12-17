package com.author.crm.application.service;

import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;

import java.util.List;

public interface TrainingService {
    Training createForTrainer(String username, Training training);

    void deleteForTrainer(String username, Long trainingId);

    Training select(Long id);

    List<Training> selectAll();

    List<Training> getTraineeTrainings(String traineeUsername, TraineeTrainingCriteria criteria);

    List<Training> getTrainerTrainings(String trainerUsername, TrainerTrainingCriteria criteria);
}
