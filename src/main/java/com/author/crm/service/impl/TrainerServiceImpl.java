package com.author.crm.service.impl;

import com.author.crm.dao.TrainerDao;
import com.author.crm.model.Trainer;
import com.author.crm.model.User;
import com.author.crm.service.TrainerService;
import com.author.crm.service.TrainingTypeService;
import com.author.crm.util.CredentialGenerator;
import com.author.crm.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class TrainerServiceImpl implements TrainerService {
    private static final Logger LOG = LoggerFactory.getLogger(TrainerServiceImpl.class);
    private static final String TRAINER_NOT_FOUND_TEMPLATE = "Trainer not found: %s";
    private static final String PROFILE_TYPE = "trainer";
    private static final String PROFILE_TYPE_DISPLAY_NAME = "Trainer";

    private final TrainerDao dao;
    private final UsernameGenerator usernameGenerator;
    private final TrainingTypeService trainingTypeService;

    public TrainerServiceImpl(TrainerDao dao, UsernameGenerator usernameGenerator, TrainingTypeService trainingTypeService) {
        this.dao = dao;
        this.usernameGenerator = usernameGenerator;
        this.trainingTypeService = trainingTypeService;
    }

    @Override
    public Trainer create(Trainer trainer) {
        ValidationUtils.validateTrainerForCreate(trainer);
        trainer.setSpecialization(trainingTypeService.getExistingTrainingType(trainer.getSpecialization()));

        User trainerUser = trainer.getUser();

        return usernameGenerator.createWithUniqueUsername(
                trainerUser.getFirstName(),
                trainerUser.getLastName(),
                username -> {
                    trainerUser.setUsername(username);
                    trainerUser.setPassword(CredentialGenerator.password());
                    LOG.info("Creating trainer profile: {}", username);

                    return dao.create(trainer);
                }
        );
    }

    @Override
    public Trainer update(Trainer trainer) {
        ValidationUtils.validateTrainerForUpdate(trainer);

        return applyUpdate(getExistingTrainer(trainer), trainer);
    }

    @Override
    public Trainer updateByUsername(String username, Trainer trainer) {
        ValidationUtils.validateTrainerForCreate(trainer);

        return applyUpdate(selectByUsername(username), trainer);
    }

    @Override
    public Trainer select(Long id) {
        LOG.debug("Selecting trainer profile: {}", id);

        return dao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(TRAINER_NOT_FOUND_TEMPLATE.formatted(id)));
    }

    @Override
    public Trainer selectByUsername(String username) {
        LOG.debug("Selecting trainer profile by username: {}", username);

        return dao.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(TRAINER_NOT_FOUND_TEMPLATE.formatted(username)));
    }

    @Override
    public Trainer getExistingTrainer(Trainer reference) {
        Long id = Objects.requireNonNull(reference).getId();
        User user = reference.getUser();
        String username = user != null ? user.getUsername() : null;
        Trainer existing = null;

        if (id != null) {
            existing = dao.findById(id).orElse(null);
        }

        if (existing == null && username != null) {
            existing = dao.findByUsername(username).orElse(null);
        }

        if (existing == null) {
            String identifier = id != null ? id.toString() : username;

            throw new IllegalArgumentException(TRAINER_NOT_FOUND_TEMPLATE.formatted(identifier));
        }

        return existing;
    }

    @Override
    public List<Trainer> selectAll() {
        LOG.debug("Selecting all trainer profiles");

        return dao.findAll();
    }

    @Override
    public boolean changePassword(String username, String oldPassword, String newPassword) {
        ValidationUtils.validatePassword(newPassword);
        Trainer trainer = selectByUsername(username);

        ValidationUtils.validateOldPassword(username, PROFILE_TYPE, oldPassword, trainer.getUser().getPassword());

        trainer.getUser().setPassword(newPassword);
        dao.update(trainer);
        LOG.info("Password successfully changed for trainer: {}", username);

        return true;
    }

    @Override
    public boolean activateDeactivate(String username, boolean active) {
        Trainer trainer = selectByUsername(username);
        User user = trainer.getUser();

        ValidationUtils.validateActiveStatusChange(username, PROFILE_TYPE_DISPLAY_NAME, user.isActive(), active);
        user.setActive(active);
        dao.update(trainer);
        LOG.info("Updated active status for trainer {} to {}", username, active);

        return true;
    }

    @Override
    public List<Trainer> getUnassignedTrainersForTrainee(String traineeUsername) {
        LOG.debug("Fetching unassigned trainers for trainee: {}", traineeUsername);

        return dao.findUnassignedTrainersByTraineeUsername(traineeUsername);
    }

    private Trainer applyUpdate(Trainer existing, Trainer trainer) {
        User user = existing.getUser();
        User trainerUser = trainer.getUser();

        user.setFirstName(trainerUser.getFirstName());
        user.setLastName(trainerUser.getLastName());
        existing.setSpecialization(trainingTypeService.getExistingTrainingType(trainer.getSpecialization()));
        dao.update(existing);
        LOG.info("Updated trainer profile: {}", user.getUsername());

        return existing;
    }
}
