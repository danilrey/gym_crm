package com.author.crm.infrastructure.dao;

import com.author.crm.infrastructure.entity.TraineeEntity;
import com.author.crm.infrastructure.entity.TrainerEntity;
import com.author.crm.infrastructure.entity.TrainingEntity;
import com.author.crm.infrastructure.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.entity.UserEntity;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
import com.author.crm.model.TrainingType;
import com.author.crm.model.User;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

final class PersistenceMapper {
    private PersistenceMapper() {
    }

    static User toUser(UserEntity entity) {
        if (entity == null) {
            return null;
        }

        return new User(
                entity.getId(),
                entity.getFirstName(),
                entity.getLastName(),
                entity.getUsername(),
                entity.getPassword(),
                entity.getActive()
        );
    }

    static void copyUser(User source, UserEntity target) {
        target.setFirstName(source.getFirstName());
        target.setLastName(source.getLastName());
        target.setUsername(source.getUsername());
        target.setPassword(source.getPassword());
        target.setActive(source.isActive());
    }

    static TrainingType toType(TrainingTypeEntity entity) {
        if (entity == null) {
            return null;
        }

        return new TrainingType(entity.getId(), entity.getTrainingTypeName());
    }

    static Trainee toTraineeProfile(TraineeEntity entity) {
        if (entity == null) {
            return null;
        }
        Trainee profile = toTraineeReference(entity);

        profile.setTrainers(entity.getTrainers().stream()
                .map(PersistenceMapper::toTrainerReference)
                .collect(Collectors.toCollection(LinkedHashSet::new)));

        List<Training> trainings = entity.getTrainings().stream()
                .map(PersistenceMapper::toTraining).toList();

        profile.setTrainings(new ArrayList<>(trainings));

        return profile;
    }

    static Trainer toTrainerProfile(TrainerEntity entity) {
        if (entity == null) {
            return null;
        }
        Trainer profile = toTrainerReference(entity);
        List<Trainee> trainees = entity.getTrainees().stream().map(PersistenceMapper::toTraineeReference).toList();
        List<Training> trainings = entity.getTrainings().stream().map(PersistenceMapper::toTraining).toList();

        profile.setTrainees(new ArrayList<>(trainees));
        profile.setTrainings(new ArrayList<>(trainings));

        return profile;
    }

    static Training toTraining(TrainingEntity entity) {
        if (entity == null) {
            return null;
        }

        return new Training(
                entity.getId(),
                toTraineeReference(entity.getTrainee()),
                toTrainerReference(entity.getTrainer()),
                entity.getName(),
                toType(entity.getType()),
                entity.getDate(),
                entity.getDuration()
        );
    }

    private static Trainee toTraineeReference(TraineeEntity entity) {
        if (entity == null) {
            return null;
        }

        return new Trainee(
                entity.getId(),
                toUser(entity.getUser()),
                entity.getDateOfBirth(),
                entity.getAddress()
        );
    }

    static Trainer toTrainerReference(TrainerEntity entity) {
        if (entity == null) {
            return null;
        }

        return new Trainer(
                entity.getId(),
                toUser(entity.getUser()),
                toType(entity.getSpecialization())
        );
    }
}
