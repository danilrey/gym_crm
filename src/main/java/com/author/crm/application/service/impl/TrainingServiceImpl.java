package com.author.crm.application.service.impl;

import com.author.crm.domain.dao.TrainingDao;
import com.author.crm.domain.exception.AccessDeniedException;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainerTrainingCriteria;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.application.service.TraineeService;
import com.author.crm.application.service.TrainerService;
import com.author.crm.application.service.TrainingService;
import com.author.crm.application.service.TrainingTypeService;
import com.author.crm.application.workload.TrainerWorkloadNotifier;
import com.author.crm.domain.model.User;
import com.author.crm.domain.validation.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TrainingServiceImpl implements TrainingService {
    private static final Logger LOG = LoggerFactory.getLogger(TrainingServiceImpl.class);
    private static final String TRAINING_NOT_FOUND_TEMPLATE = "Training not found: %d";
    private static final String TRAINING_TRAINER_MISMATCH_MESSAGE = "Training must belong to the authenticated trainer";

    private final TrainingDao dao;
    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingTypeService trainingTypeService;
    private final TrainerWorkloadNotifier workloadNotifier;

    public TrainingServiceImpl(TrainingDao dao,
                               TraineeService traineeService,
                               TrainerService trainerService,
                               TrainingTypeService trainingTypeService,
                               TrainerWorkloadNotifier workloadNotifier) {
        this.dao = dao;
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingTypeService = trainingTypeService;
        this.workloadNotifier = workloadNotifier;
    }

    @Override
    @Transactional
    public Training createForTrainer(String username, Training training) {
        ValidationUtils.validateTraining(training);

        Trainer trainer = trainerService.selectByUsername(training.getTrainer().getUser().getUsername());
        User trainerUser = trainer.getUser();

        if (!username.equals(trainerUser.getUsername())) {
            LOG.warn("Trainer {} attempted to create a training for trainer {}", username, trainerUser.getUsername());

            throw new AccessDeniedException(TRAINING_TRAINER_MISMATCH_MESSAGE);
        }
        Trainee trainee = traineeService.selectByUsername(training.getTrainee().getUser().getUsername());

        return create(training, trainee, trainer);
    }

    @Override
    @Transactional
    public void deleteForTrainer(String username, Long trainingId) {
        Training training = select(trainingId);
        String trainerUsername = training.getTrainer().getUser().getUsername();

        if (!username.equals(trainerUsername)) {
            LOG.warn("Trainer {} attempted to delete training {} belonging to trainer {}",
                    username, trainingId, trainerUsername);

            throw new AccessDeniedException(TRAINING_TRAINER_MISMATCH_MESSAGE);
        }

        dao.deleteById(trainingId);
        LOG.info("Deleted training profile: {}", trainingId);
        workloadNotifier.notifyTrainingDeleted(training);
    }

    @Override
    public Training select(Long id) {
        LOG.debug("Selecting training profile: {}", id);

        return dao.findById(id).orElseThrow(
                () -> new ResourceNotFoundException(TRAINING_NOT_FOUND_TEMPLATE.formatted(id)));
    }

    @Override
    public List<Training> selectAll() {
        LOG.debug("Selecting all training profiles");

        return dao.findAll();
    }

    @Override
    public List<Training> getTraineeTrainings(String traineeUsername, TraineeTrainingCriteria criteria) {
        if (criteria != null) {
            ValidationUtils.validateTrainingPeriod(criteria.fromDate(), criteria.toDate());
        }
        LOG.debug("Getting trainee trainings for: {}", traineeUsername);

        return dao.findTraineeTrainings(traineeUsername, criteria);
    }

    @Override
    public List<Training> getTrainerTrainings(String trainerUsername, TrainerTrainingCriteria criteria) {
        if (criteria != null) {
            ValidationUtils.validateTrainingPeriod(criteria.fromDate(), criteria.toDate());
        }
        LOG.debug("Getting trainer trainings for: {}", trainerUsername);

        return dao.findTrainerTrainings(trainerUsername, criteria);
    }

    private Training create(Training training, Trainee trainee, Trainer trainer) {
        TrainingType type = training.getType();

        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setType(type != null
                ? trainingTypeService.requireExisting(type)
                : trainer.getSpecialization());

        traineeService.addTrainerIfMissing(trainee, trainer);
        LOG.info("Creating training profile: {}", training.getName());

        Training created = dao.create(training);
        workloadNotifier.notifyTrainingAdded(created);

        return created;
    }
}
