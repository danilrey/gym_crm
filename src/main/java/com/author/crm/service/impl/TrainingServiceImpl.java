package com.author.crm.service.impl;

import com.author.crm.dao.TrainingDao;
import com.author.crm.exception.AuthenticationException;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
import com.author.crm.model.TrainingType;
import com.author.crm.service.TraineeService;
import com.author.crm.service.TrainerService;
import com.author.crm.service.TrainingService;
import com.author.crm.service.TrainingTypeService;
import com.author.crm.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class TrainingServiceImpl implements TrainingService {
    private static final Logger LOG = LoggerFactory.getLogger(TrainingServiceImpl.class);
    private static final String TRAINING_NOT_FOUND_TEMPLATE = "Training not found: %d";
    private static final String TRAINING_TRAINER_MISMATCH_MESSAGE = "Training must belong to the authenticated trainer";

    private final TrainingDao dao;
    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingTypeService trainingTypeService;

    public TrainingServiceImpl(TrainingDao dao,
                               TraineeService traineeService,
                               TrainerService trainerService,
                               TrainingTypeService trainingTypeService) {
        this.dao = dao;
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingTypeService = trainingTypeService;
    }

    @Override
    public Training createForTrainer(String username, Training training) {
        ValidationUtils.validateTraining(training);
        Trainer trainer = trainerService.getExistingTrainer(training.getTrainer());

        if (!username.equals(trainer.getUser().getUsername())) {
            LOG.warn("Trainer {} attempted to create a training for trainer {}", username, trainer.getUser().getUsername());

            throw new AuthenticationException(TRAINING_TRAINER_MISMATCH_MESSAGE);
        }
        Trainee trainee = traineeService.getExistingTrainee(training.getTrainee());

        return create(training, trainee, trainer);
    }

    @Override
    public Training select(Long id) {
        LOG.debug("Selecting training profile: {}", id);

        return dao.findById(id).orElseThrow(() -> new IllegalArgumentException(TRAINING_NOT_FOUND_TEMPLATE.formatted(id)));
    }

    @Override
    public List<Training> selectAll() {
        LOG.debug("Selecting all training profiles");

        return dao.findAll();
    }

    @Override
    public List<Training> getTraineeTrainings(String traineeUsername, LocalDate fromDate, LocalDate toDate, String trainerName, String trainingTypeName) {
        LOG.debug("Getting trainee trainings for: {}", traineeUsername);

        return dao.findTraineeTrainings(traineeUsername, fromDate, toDate, trainerName, trainingTypeName);
    }

    @Override
    public List<Training> getTrainerTrainings(String trainerUsername, LocalDate fromDate, LocalDate toDate, String traineeName) {
        LOG.debug("Getting trainer trainings for: {}", trainerUsername);

        return dao.findTrainerTrainings(trainerUsername, fromDate, toDate, traineeName);
    }

    private Training create(Training training, Trainee trainee, Trainer trainer) {
        TrainingType type = training.getType();

        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setType(type != null
                ? trainingTypeService.getExistingTrainingType(type)
                : trainer.getSpecialization());

        traineeService.addTrainerIfMissing(trainee, trainer);
        LOG.info("Creating training profile: {}", training.getName());

        return dao.create(training);
    }
}
