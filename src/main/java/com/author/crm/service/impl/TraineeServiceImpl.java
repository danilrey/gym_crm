package com.author.crm.service.impl;

import com.author.crm.dao.TraineeDao;
import com.author.crm.dao.TrainerDao;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.User;
import com.author.crm.service.TraineeService;
import com.author.crm.util.CredentialGenerator;
import com.author.crm.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class TraineeServiceImpl implements TraineeService {
    private static final Logger LOG = LoggerFactory.getLogger(TraineeServiceImpl.class);
    private static final String TRAINEE_NOT_FOUND_TEMPLATE = "Trainee not found: %s";
    private static final String TRAINER_NOT_FOUND_TEMPLATE = "Trainer not found: %s";
    private static final String PROFILE_TYPE = "trainee";
    private static final String PROFILE_TYPE_DISPLAY_NAME = "Trainee";

    private final TraineeDao dao;
    private final TrainerDao trainerDao;
    private final UsernameGenerator usernameGenerator;

    public TraineeServiceImpl(TraineeDao dao, TrainerDao trainerDao, UsernameGenerator usernameGenerator) {
        this.dao = dao;
        this.trainerDao = trainerDao;
        this.usernameGenerator = usernameGenerator;
    }

    @Override
    public Trainee create(Trainee trainee) {
        ValidationUtils.validateTraineeForCreate(trainee);

        User traineeUser = trainee.getUser();

        return usernameGenerator.createWithUniqueUsername(
                traineeUser.getFirstName(),
                traineeUser.getLastName(),
                username -> {
                    traineeUser.setUsername(username);
                    traineeUser.setPassword(CredentialGenerator.password());
                    LOG.info("Creating trainee profile: {}", username);

                    return dao.create(trainee);
                }
        );
    }

    @Override
    public Trainee update(Trainee trainee) {
        ValidationUtils.validateTraineeForUpdate(trainee);

        return applyUpdate(getExistingTrainee(trainee), trainee);
    }

    @Override
    public Trainee updateByUsername(String username, Trainee trainee) {
        ValidationUtils.validateTraineeForCreate(trainee);

        return applyUpdate(selectByUsername(username), trainee);
    }

    @Override
    public void delete(Long id) {
        if (dao.deleteById(id)) {
            LOG.info("Deleted trainee profile: {}", id);
        } else {
            LOG.warn("Cannot delete missing trainee profile: {}", id);

            throw new IllegalArgumentException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(id));
        }
    }

    @Override
    public void deleteByUsername(String username) {
        if (dao.deleteByUsername(username)) {
            LOG.info("Deleted trainee profile by username: {}", username);
        } else {
            LOG.warn("Cannot delete missing trainee profile by username: {}", username);

            throw new IllegalArgumentException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(username));
        }
    }

    @Override
    public Trainee select(Long id) {
        LOG.debug("Selecting trainee profile: {}", id);

        return dao.findById(id).orElseThrow(
                        () -> new IllegalArgumentException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(id)));
    }

    @Override
    public Trainee selectByUsername(String username) {
        LOG.debug("Selecting trainee profile by username: {}", username);

        return dao.findByUsername(username)
                .orElseThrow(
                        () -> new IllegalArgumentException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(username)));
    }

    @Override
    public Trainee getExistingTrainee(Trainee reference) {
        String username = reference != null && reference.getUser() != null
                ? reference.getUser().getUsername()
                : null;
        Trainee existing = null;

        if (reference != null && reference.getId() != null) {
            existing = dao.findById(reference.getId()).orElse(null);
        }

        if (existing == null && username != null) {
            existing = dao.findByUsername(username).orElse(null);
        }

        if (existing == null) {
            String identifier = reference == null ? null
                    : reference.getId() != null ? reference.getId().toString() : username;

            throw new IllegalArgumentException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(identifier));
        }

        return existing;
    }

    @Override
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
    public boolean changePassword(String username, String oldPassword, String newPassword) {
        ValidationUtils.validatePassword(newPassword);
        Trainee trainee = selectByUsername(username);

        ValidationUtils.validateOldPassword(username, PROFILE_TYPE, oldPassword, trainee.getUser().getPassword());

        trainee.getUser().setPassword(newPassword);
        dao.update(trainee);
        LOG.info("Password successfully changed for trainee: {}", username);

        return true;
    }

    @Override
    public boolean activateDeactivate(String username, boolean active) {
        Trainee trainee = selectByUsername(username);

        ValidationUtils.validateActiveStatusChange(username, PROFILE_TYPE_DISPLAY_NAME, trainee.getUser().isActive(), active);
        trainee.getUser().setActive(active);
        dao.update(trainee);
        LOG.info("Updated active status for trainee {} to {}", username, active);

        return true;
    }

    @Override
    public List<Trainer> updateTraineeTrainersList(String traineeUsername, List<String> trainerUsernames) {
        Trainee trainee = selectByUsername(traineeUsername);
        Set<Trainer> desiredTrainers = new LinkedHashSet<>();

        if (trainerUsernames != null) {
            for (String username : trainerUsernames) {
                Trainer trainer = trainerDao.findByUsername(username)
                        .orElseThrow(() -> {
                            LOG.warn("Cannot assign missing trainer {} to trainee {}", username, traineeUsername);

                            return new IllegalArgumentException(TRAINER_NOT_FOUND_TEMPLATE.formatted(username));
                        });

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
        existing.setDateOfBirth(trainee.getDateOfBirth());
        existing.setAddress(trainee.getAddress());
        dao.update(existing);
        LOG.info("Updated trainee profile: {}", existingUser.getUsername());

        return existing;
    }
}
