package com.author.crm.application.service.impl;

import com.author.crm.domain.dao.TrainerDao;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.User;
import com.author.crm.application.security.PasswordHasher;
import com.author.crm.application.service.TrainerService;
import com.author.crm.application.service.TrainingTypeService;
import com.author.crm.application.util.CredentialGenerator;
import com.author.crm.domain.validation.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TrainerServiceImpl implements TrainerService {
    private static final Logger LOG = LoggerFactory.getLogger(TrainerServiceImpl.class);
    private static final String TRAINER_NOT_FOUND_TEMPLATE = "Trainer not found: %s";

    private final TrainerDao dao;
    private final UsernameGenerator usernameGenerator;
    private final TrainingTypeService trainingTypeService;
    private final PasswordHasher passwordHasher;

    public TrainerServiceImpl(TrainerDao dao,
                              UsernameGenerator usernameGenerator,
                              TrainingTypeService trainingTypeService,
                              PasswordHasher passwordHasher) {
        this.dao = dao;
        this.usernameGenerator = usernameGenerator;
        this.trainingTypeService = trainingTypeService;
        this.passwordHasher = passwordHasher;
    }

    @Override
    @Transactional
    public Trainer create(Trainer trainer) {
        ValidationUtils.validateTrainerForCreate(trainer);
        trainer.setSpecialization(trainingTypeService.requireExisting(trainer.getSpecialization()));

        User trainerUser = trainer.getUser();

        return usernameGenerator.createWithUniqueUsername(
                trainerUser.getFirstName(),
                trainerUser.getLastName(),
                username -> {
                    String rawPassword = CredentialGenerator.password();
                    trainerUser.setUsername(username);
                    trainerUser.setPassword(passwordHasher.encode(rawPassword));
                    LOG.info("Creating trainer profile: {}", username);

                    Trainer created = dao.create(trainer);
                    created.getUser().setPassword(rawPassword);

                    return created;
                }
        );
    }

    @Override
    @Transactional
    public Trainer update(Trainer trainer) {
        ValidationUtils.validateTrainerForUpdate(trainer);

        return applyUpdate(selectByUsername(trainer.getUser().getUsername()), trainer);
    }

    @Override
    @Transactional
    public Trainer updateByUsername(String username, Trainer trainer) {
        ValidationUtils.validateTrainerForUpdate(trainer);

        return applyUpdate(selectByUsername(username), trainer);
    }

    @Override
    public Trainer select(Long id) {
        LOG.debug("Selecting trainer profile: {}", id);

        return dao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(TRAINER_NOT_FOUND_TEMPLATE.formatted(id)));
    }

    @Override
    public Trainer selectByUsername(String username) {
        LOG.debug("Selecting trainer profile by username: {}", username);

        return dao.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException(TRAINER_NOT_FOUND_TEMPLATE.formatted(username)));
    }

    @Override
    public List<Trainer> selectAll() {
        LOG.debug("Selecting all trainer profiles");

        return dao.findAll();
    }

    @Override
    public List<Trainer> getUnassignedTrainersForTrainee(String traineeUsername) {
        LOG.debug("Fetching unassigned trainers for trainee: {}", traineeUsername);

        return dao.findUnassignedTrainersByTraineeUsername(traineeUsername);
    }

    private Trainer applyUpdate(Trainer existing, Trainer trainer) {
        User user = existing.getUser();
        User trainerUser = trainer.getUser();
        TrainingType specialization = trainer.getSpecialization();

        user.setFirstName(trainerUser.getFirstName());
        user.setLastName(trainerUser.getLastName());
        user.setActive(trainerUser.isActive());

        if (specialization != null) {
            existing.setSpecialization(trainingTypeService.requireExisting(specialization));
        }
        dao.update(existing);
        LOG.info("Updated trainer profile: {}", user.getUsername());

        return existing;
    }
}
