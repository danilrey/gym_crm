package com.author.crm.dao;

import com.author.crm.model.Training;

import java.time.LocalDate;
import java.util.List;

public interface TrainingDao extends CrudDao<Training> {
    List<Training> findTraineeTrainings(String traineeUsername, LocalDate fromDate, LocalDate toDate, String trainerName, String trainingTypeName);

    List<Training> findTrainerTrainings(String trainerUsername, LocalDate fromDate, LocalDate toDate, String traineeName);
}
