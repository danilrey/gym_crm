package com.author.crm.application.service.impl;

import com.author.crm.domain.dao.TraineeDao;
import com.author.crm.domain.dao.TrainerDao;
import com.author.crm.domain.dao.TrainingDao;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.User;
import com.author.crm.application.security.PasswordHasher;
import com.author.crm.application.service.TraineeService;
import com.author.crm.application.util.CredentialGenerator;
import com.author.crm.application.workload.TrainerWorkloadNotifier;
import com.author.crm.domain.validation.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class TraineeServiceImpl implements TraineeService {
    private static final Logger LOG = LoggerFactory.getLogger(TraineeServiceImpl.class);
    private static final String TRAINEE_NOT_FOUND_TEMPLATE = "Trainee not found: %s";
    private static final String TRAINER_NOT_FOUND_TEMPLATE = "Trainer not found: %s";

    private final TraineeDao dao;
    private final TrainerDao trainerDao;
    private final TrainingDao trainingDao;
    private final UsernameGenerator usernameGenerator;
    private final PasswordHasher passwordHasher;
    private final TrainerWorkloadNotifier workloadNotifier;

    public TraineeServiceImpl(TraineeDao dao,
                              TrainerDao trainerDao,
                              TrainingDao trainingDao,
                              UsernameGenerator usernameGenerator,
                              PasswordHasher passwordHasher,
                              TrainerWorkloadNotifier workloadNotifier) {
        this.dao = dao;
        this.trainerDao = trainerDao;
        this.trainingDao = trainingDao;
        this.usernameGenerator = usernameGenerator;
        this.passwordHasher = passwordHasher;
        this.workloadNotifier = workloadNotifier;
    }

    @Override
    @Transactional
    public Trainee create(Trainee trainee) {
        ValidationUtils.validateTraineeForCreate(trainee);

        User traineeUser = trainee.getUser();

        return usernameGenerator.createWithUniqueUsername(
                traineeUser.getFirstName(),
                traineeUser.getLastName(),
                username -> {
                    String rawPassword = CredentialGenerator.password();
                    traineeUser.setUsername(username);
                    traineeUser.setPassword(passwordHasher.encode(rawPassword));
                    LOG.info("Creating trainee profile: {}", username);

                    Trainee created = dao.create(trainee);
                    created.getUser().setPassword(rawPassword);

                    return created;
                }
        );
    }

    @Override
    @Transactional
    public Trainee update(Trainee trainee) {
        ValidationUtils.validateTraineeForUpdate(trainee);

        return applyUpdate(selectByUsername(trainee.getUser().getUsername()), trainee);
    }

    @Override
    @Transactional
    public Trainee updateByUsername(String username, Trainee trainee) {
        ValidationUtils.validateTraineeForUpdate(trainee);

        return applyUpdate(selectByUsername(username), trainee);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        List<Training> traineeTrainings = dao.findById(id)
                .map(trainee -> trainingDao.findTraineeTrainings(trainee.getUser().getUsername(), null))
                .orElse(List.of());

        if (dao.deleteById(id)) {
            LOG.info("Deleted trainee profile: {}", id);
            workloadNotifier.notifyTrainingsDeleted(traineeTrainings);
        } else {
            LOG.warn("Cannot delete missing trainee profile: {}", id);

            throw new ResourceNotFoundException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(id));
        }
    }

    @Override
    @Transactional
    public void deleteByUsername(String username) {
        List<Training> traineeTrainings = username != null
                ? trainingDao.findTraineeTrainings(username, null)
                : List.of();

        if (dao.deleteByUsername(username)) {
            LOG.info("Deleted trainee profile by username: {}", username);
            workloadNotifier.notifyTrainingsDeleted(traineeTrainings);
        } else {
            LOG.warn("Cannot delete missing trainee profile by username: {}", username);

            throw new ResourceNotFoundException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(username));
        }
    }

    @Override
    public Trainee select(Long id) {
        LOG.debug("Selecting trainee profile: {}", id);

        return dao.findById(id).orElseThrow(
                        () -> new ResourceNotFoundException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(id)));
    }

    @Override
    public Trainee selectByUsername(String username) {
        LOG.debug("Selecting trainee profile by username: {}", username);

        return dao.findByUsername(username)
                .orElseThrow(
                        () -> new ResourceNotFoundException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(username)));
    }

    @Override
    @Transactional
    public void addTrainerIfMissing(Trainee trainee, Trainer trainer) {
        if (trainee.getTrainers().add(trainer)) {
            dao.update(trainee);
            LOG.info("Added trainer {} to trainee {}", trainer.getUser().getUsername(), trainee.getUser().getUsername());
        }
    }

    @Override
    public List<Trainee> selectAll() {
        LOG.debug("Selecting all trainee profiles");

        return dao.findAll();
    }

    @Override
    @Transactional
    public List<Trainer> updateTraineeTrainersList(String traineeUsername, List<String> trainerUsernames) {
        Trainee trainee = selectByUsername(traineeUsername);
        Set<Trainer> desiredTrainers = new LinkedHashSet<>();

        if (trainerUsernames != null && !trainerUsernames.isEmpty()) {
            Set<String> uniqueUsernames = new LinkedHashSet<>(trainerUsernames);
            Map<String, Trainer> trainersByUsername = trainerDao.findByUsernames(uniqueUsernames).stream()
                    .collect(Collectors.toMap(trainer -> trainer.getUser().getUsername(), Function.identity()));

            for (String username : uniqueUsernames) {
                Trainer trainer = trainersByUsername.get(username);

                if (trainer == null) {
                    LOG.warn("Cannot assign missing trainer {} to trainee {}", username, traineeUsername);

                    throw new ResourceNotFoundException(TRAINER_NOT_FOUND_TEMPLATE.formatted(username));
                }
                desiredTrainers.add(trainer);
            }
        }
        trainee.setTrainers(desiredTrainers);
        dao.update(trainee);
        LOG.info("Updated trainers list for trainee: {}, total trainers: {}", traineeUsername, desiredTrainers.size());

        return List.copyOf(desiredTrainers);
    }

    private Trainee applyUpdate(Trainee existing, Trainee trainee) {
        User existingUser = existing.getUser();
        User traineeUser = trainee.getUser();

        existingUser.setFirstName(traineeUser.getFirstName());
        existingUser.setLastName(traineeUser.getLastName());
        existingUser.setActive(traineeUser.isActive());
        existing.setDateOfBirth(trainee.getDateOfBirth());
        existing.setAddress(trainee.getAddress());
        dao.update(existing);
        LOG.info("Updated trainee profile: {}", existingUser.getUsername());

        return existing;
    }
}
