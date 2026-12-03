package com.author.crm.service.impl;

import com.author.crm.dao.TraineeDao;
import com.author.crm.dao.TrainerDao;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.service.TraineeService;
import com.author.crm.util.CredentialGenerator;
import com.author.crm.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
@Service
@Transactional
public class TraineeServiceImpl implements TraineeService {
    private static final Logger LOG = LoggerFactory.getLogger(TraineeServiceImpl.class);
    private static final String TRAINEE_NOT_FOUND_TEMPLATE = "Trainee not found: %s";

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

        return usernameGenerator.createWithUniqueUsername(trainee.getFirstName(), trainee.getLastName(), username -> {
            trainee.setUsername(username);
            trainee.setPassword(CredentialGenerator.password());
            LOG.info("Creating trainee profile: {}", username);

            return dao.create(trainee);
        });
    }

    @Override
    public Trainee update(Trainee trainee) {
        ValidationUtils.validateTraineeForUpdate(trainee);
        LOG.info("Updating trainee profile: {}", trainee.getId() != null ? trainee.getId() : trainee.getUsername());

        Trainee existing = getExistingTrainee(trainee);

        existing.setFirstName(trainee.getFirstName());
        existing.setLastName(trainee.getLastName());
        existing.setDateOfBirth(trainee.getDateOfBirth());
        existing.setAddress(trainee.getAddress());
        existing.setActive(trainee.isActive());

        dao.update(existing);

        return existing;
    }

    @Override
    public void delete(Long id) {
        if (dao.deleteById(id)) {
            LOG.info("Deleted trainee profile: {}", id);
        } else {
            LOG.warn("Cannot delete missing trainee profile: {}", id);

            throw new IllegalArgumentException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(String.valueOf(id)));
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
        LOG.info("Selecting trainee profile: {}", id);

        return dao.findById(id).orElseThrow(() -> new IllegalArgumentException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(id)));
    }

    @Override
    public Trainee selectByUsername(String username) {
        LOG.info("Selecting trainee profile by username: {}", username);

        return dao.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(username)));
    }

    @Override
    public Trainee getExistingTrainee(Trainee reference) {
        Trainee existing = null;

        if (reference != null && reference.getId() != null) {
            existing = dao.findById(reference.getId()).orElse(null);
        }

        if (existing == null && reference != null && reference.getUsername() != null) {
            existing = dao.findByUsername(reference.getUsername()).orElse(null);
        }

        if (existing == null) {
            String identifier = reference == null ? null
                    : reference.getId() != null ? String.valueOf(reference.getId()) : reference.getUsername();
            throw new IllegalArgumentException(TRAINEE_NOT_FOUND_TEMPLATE.formatted(identifier));
        }

        return existing;
    }

    @Override
    public void addTrainerIfMissing(Trainee trainee, Trainer trainer) {
        if (!trainee.getTrainers().contains(trainer)) {
            trainee.getTrainers().add(trainer);
            dao.update(trainee);
            LOG.info("Added trainer {} to trainee {}", trainer.getUsername(), trainee.getUsername());
        }
    }

    @Override
    public List<Trainee> selectAll() {
        LOG.info("Selecting all trainee profiles");

        return dao.findAll();
    }

    @Override
    public boolean changePassword(String username, String oldPassword, String newPassword) {
        ValidationUtils.validatePassword(newPassword);
        Trainee trainee = selectByUsername(username);

        ValidationUtils.validateOldPassword(username, "trainee", oldPassword, trainee.getPassword());

        trainee.setPassword(newPassword);
        dao.update(trainee);
        LOG.info("Password successfully changed for trainee: {}", username);

        return true;
    }

    @Override
    public boolean activateDeactivate(String username, boolean active) {
        Trainee trainee = selectByUsername(username);

        ValidationUtils.validateActiveStatusChange(username, "Trainee", trainee.isActive(), active);
        trainee.setActive(active);
        dao.update(trainee);
        LOG.info("Updated active status for trainee {} to {}", username, active);

        return true;
    }

    @Override
    public boolean matchCredentials(String username, String password) {
        if (username == null || password == null) {
            return false;
        }

        return dao.findByUsername(username)
                .map(trainee -> password.equals(trainee.getPassword()))
                .orElse(false);
    }

    @Override
    public List<Trainer> updateTraineeTrainersList(String traineeUsername, List<String> trainerUsernames) {
        LOG.info("Updating trainers list for trainee: {}", traineeUsername);
        Trainee trainee = selectByUsername(traineeUsername);
        List<Trainer> newTrainers = new ArrayList<>();

        if (trainerUsernames != null && trainerDao != null) {
            for (String username : trainerUsernames) {
                trainerDao.findByUsername(username).ifPresent(newTrainers::add);
            }
        }

        trainee.setTrainers(newTrainers);
        dao.update(trainee);
        LOG.info("Updated trainers list for trainee: {}, total trainers: {}", traineeUsername, newTrainers.size());

        return newTrainers;
    }
}
