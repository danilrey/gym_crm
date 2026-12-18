package com.author.crm.domain.dao;

import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;

import java.util.List;

public interface TrainingDao extends CrudDao<Training> {
    boolean deleteById(Long id);

    List<Training> findTraineeTrainings(String traineeUsername, TraineeTrainingCriteria criteria);

    List<Training> findTrainerTrainings(String trainerUsername, TrainerTrainingCriteria criteria);
}
