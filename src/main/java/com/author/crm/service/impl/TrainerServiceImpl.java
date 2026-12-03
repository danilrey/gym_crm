package com.author.crm.service.impl;

import com.author.crm.dao.TrainerDao;
import com.author.crm.model.Trainer;
import com.author.crm.service.TrainerService;
import com.author.crm.service.TrainingTypeService;
import com.author.crm.util.CredentialGenerator;
import com.author.crm.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TrainerServiceImpl implements TrainerService {
    private static final Logger LOG = LoggerFactory.getLogger(TrainerServiceImpl.class);
    private static final String TRAINER_NOT_FOUND_TEMPLATE = "Trainer not found: %s";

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

        return usernameGenerator.createWithUniqueUsername(trainer.getFirstName(), trainer.getLastName(), username -> {
            trainer.setUsername(username);
            trainer.setPassword(CredentialGenerator.password());
            LOG.info("Creating trainer profile: {}", username);

            return dao.create(trainer);
        });
    }

    @Override
    public Trainer update(Trainer trainer) {
        ValidationUtils.validateTrainerForUpdate(trainer);
        LOG.info("Updating trainer profile: {}", trainer.getId() != null ? trainer.getId() : trainer.getUsername());

        Trainer existing = getExistingTrainer(trainer);

        existing.setFirstName(trainer.getFirstName());
        existing.setLastName(trainer.getLastName());
        existing.setActive(trainer.isActive());
        existing.setSpecialization(trainingTypeService.getExistingTrainingType(trainer.getSpecialization()));

        dao.update(existing);

        return existing;
    }

    @Override
    public Trainer select(Long id) {
        LOG.info("Selecting trainer profile: {}", id);

        return dao.findById(id).orElseThrow(() -> new IllegalArgumentException(TRAINER_NOT_FOUND_TEMPLATE.formatted(String.valueOf(id))));
    }

    @Override
    public Trainer selectByUsername(String username) {
        LOG.info("Selecting trainer profile by username: {}", username);

        return dao.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(TRAINER_NOT_FOUND_TEMPLATE.formatted(username)));
    }

    @Override
    public Trainer getExistingTrainer(Trainer reference) {
        Trainer existing = null;

        if (reference != null && reference.getId() != null) {
            existing = dao.findById(reference.getId()).orElse(null);
        }

        if (existing == null && reference != null && reference.getUsername() != null) {
            existing = dao.findByUsername(reference.getUsername()).orElse(null);
        }

        if (existing == null) {
            String identifier = reference == null ? null
                    : reference.getId() != null ? String.valueOf(reference.getId()) : reference.getUsername();
            throw new IllegalArgumentException(TRAINER_NOT_FOUND_TEMPLATE.formatted(identifier));
        }

        return existing;
    }

    @Override
    public List<Trainer> selectAll() {
        LOG.info("Selecting all trainer profiles");

        return dao.findAll();
    }

    @Override
    public boolean changePassword(String username, String oldPassword, String newPassword) {
        ValidationUtils.validatePassword(newPassword);
        Trainer trainer = selectByUsername(username);

        ValidationUtils.validateOldPassword(username, "trainer", oldPassword, trainer.getPassword());

        trainer.setPassword(newPassword);
        dao.update(trainer);
        LOG.info("Password successfully changed for trainer: {}", username);

        return true;
    }

    @Override
    public boolean activateDeactivate(String username, boolean active) {
        Trainer trainer = selectByUsername(username);

        ValidationUtils.validateActiveStatusChange(username, "Trainer", trainer.isActive(), active);

        trainer.setActive(active);
        dao.update(trainer);
        LOG.info("Updated active status for trainer {} to {}", username, active);

        return true;
    }

    @Override
    public List<Trainer> getUnassignedTrainersForTrainee(String traineeUsername) {
        LOG.info("Fetching unassigned trainers for trainee: {}", traineeUsername);

        return dao.findUnassignedTrainersByTraineeUsername(traineeUsername);
    }

    @Override
    public boolean matchCredentials(String username, String password) {
        if (username == null || password == null) {
            return false;
        }

        return dao.findByUsername(username)
                .map(trainer -> password.equals(trainer.getPassword()))
                .orElse(false);
    }
}
