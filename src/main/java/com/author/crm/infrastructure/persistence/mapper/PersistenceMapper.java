package com.author.crm.infrastructure.persistence.mapper;

import com.author.crm.infrastructure.persistence.entity.TraineeEntity;
import com.author.crm.infrastructure.persistence.entity.TrainerEntity;
import com.author.crm.infrastructure.persistence.entity.TrainingEntity;
import com.author.crm.infrastructure.persistence.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.persistence.entity.UserEntity;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.User;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

public final class PersistenceMapper {
    private PersistenceMapper() {
    }

    public static User toUser(UserEntity entity) {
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

    public static void copyUser(User source, UserEntity target) {
        target.setFirstName(source.getFirstName());
        target.setLastName(source.getLastName());
        target.setUsername(source.getUsername());
        target.setPassword(source.getPassword());
        target.setActive(source.isActive());
    }

    public static TrainingType toType(TrainingTypeEntity entity) {
        if (entity == null) {
            return null;
        }

        return entity.getTrainingTypeName();
    }

    public static Trainee toTraineeProfile(TraineeEntity entity) {
        if (entity == null) {
            return null;
        }
        Trainee profile = toTraineeReference(entity);

        profile.setTrainers(entity.getTrainers().stream()
                .map(PersistenceMapper::toTrainerReference)
                .collect(Collectors.toCollection(LinkedHashSet::new)));

        return profile;
    }

    public static Trainer toTrainerProfile(TrainerEntity entity) {
        if (entity == null) {
            return null;
        }
        Trainer profile = toTrainerReference(entity);
        List<Trainee> trainees = entity.getTrainees().stream()
                .map(PersistenceMapper::toTraineeReference)
                .toList();

        profile.setTrainees(new ArrayList<>(trainees));

        return profile;
    }

    public static Training toTraining(TrainingEntity entity) {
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

    public static Trainer toTrainerReference(TrainerEntity entity) {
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
