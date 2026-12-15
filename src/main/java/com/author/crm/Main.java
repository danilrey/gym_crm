package com.author.crm;

import com.author.crm.infrastructure.config.AppConfig;
import com.author.crm.application.facade.Facade;
import com.author.crm.domain.model.Credentials;
import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.LocalDate;

public class Main {
    private static final String DEMO_TRAINER_FIRST_NAME = "Ann";
    private static final String DEMO_TRAINER_LAST_NAME = "Lourine";
    private static final String DEMO_TRAINEE_FIRST_NAME = "Mike";
    private static final String DEMO_TEMPORARY_TRAINEE_FIRST_NAME = "John";
    private static final String DEMO_LAST_NAME = "Smith";
    private static final String DEMO_TEMPORARY_TRAINEE_LAST_NAME = "Stinger";
    private static final TrainingType DEMO_TRAINING_TYPE = TrainingType.FITNESS;
    private static final String DEMO_TRAINING_NAME = "Fitness Session";
    private static final String DEMO_TRAINEE_ADDRESS = "Main Street";
    private static final String DEMO_TEMPORARY_TRAINEE_ADDRESS = "Second Street";
    private static final String DEMO_UPDATED_TRAINEE_ADDRESS = "Updated Main Street";
    private static final LocalDate DEMO_TRAINEE_BIRTH_DATE = LocalDate.of(1998, 6, 15);
    private static final LocalDate DEMO_TEMPORARY_TRAINEE_BIRTH_DATE = LocalDate.of(2000, 3, 10);
    private static final int DEMO_TRAINING_DURATION_MINUTES = 60;
    private static final Logger LOG = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            Facade facade = context.getBean(Facade.class);

            LOG.info("Gym CRM started");
            runDemo(facade);
        }
    }

    private static void runDemo(Facade facade) {
        Trainer trainer = facade.createTrainer(
                new Trainer(null, DEMO_TRAINER_FIRST_NAME, DEMO_TRAINER_LAST_NAME, null, null, true,
                        DEMO_TRAINING_TYPE)
        );
        Trainee firstTrainee = facade.createTrainee(
                new Trainee(null, DEMO_TRAINEE_FIRST_NAME, DEMO_LAST_NAME, null, null, true,
                        DEMO_TRAINEE_BIRTH_DATE, DEMO_TRAINEE_ADDRESS)
        );
        Trainee temporaryTrainee = facade.createTrainee(
                new Trainee(null, DEMO_TEMPORARY_TRAINEE_FIRST_NAME, DEMO_TEMPORARY_TRAINEE_LAST_NAME, null, null, true,
                        DEMO_TEMPORARY_TRAINEE_BIRTH_DATE, DEMO_TEMPORARY_TRAINEE_ADDRESS)
        );

        firstTrainee.setAddress(DEMO_UPDATED_TRAINEE_ADDRESS);
        facade.updateTrainee(new Credentials(firstTrainee.getUser().getUsername(), firstTrainee.getUser().getPassword()), firstTrainee);

        Training training = facade.addTraining(
                new Credentials(trainer.getUser().getUsername(), trainer.getUser().getPassword()),
                new Training(firstTrainee, trainer,
                        DEMO_TRAINING_NAME, DEMO_TRAINING_TYPE,
                        LocalDate.now(), DEMO_TRAINING_DURATION_MINUTES)
        );

        LOG.info(
                "Created trainer {}, trainee {}, and training {}.",
                trainer.getUser().getUsername(),
                firstTrainee.getUser().getUsername(),
                training.getName()
        );

        facade.deleteTrainee(new Credentials(temporaryTrainee.getUser().getUsername(), temporaryTrainee.getUser().getPassword()));
        LOG.info("Deleted temporary trainee with id {}.", temporaryTrainee.getId());
    }

}
