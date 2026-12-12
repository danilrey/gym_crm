package com.author.crm.service;

import com.author.crm.model.Training;

import java.time.LocalDate;
import java.util.List;

public interface TrainingService {
    Training createForTrainer(String username, Training training);

    Training select(Long id);

    List<Training> selectAll();

    List<Training> getTraineeTrainings(String traineeUsername, LocalDate fromDate, LocalDate toDate, String trainerName, String trainingTypeName);

    List<Training> getTrainerTrainings(String trainerUsername, LocalDate fromDate, LocalDate toDate, String traineeName);
}
