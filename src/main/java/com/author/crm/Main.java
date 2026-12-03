package com.author.crm;

import com.author.crm.config.AppConfig;
import com.author.crm.facade.Facade;
import com.author.crm.model.Trainee;
import com.author.crm.model.Trainer;
import com.author.crm.model.Training;
import com.author.crm.model.TrainingType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.LocalDate;

public class Main {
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
                new Trainer(null, "Ann", "Lourine", null, null, true, new TrainingType("Fitness"))
        );
        Trainee firstTrainee = facade.createTrainee(
                new Trainee(null, "Mike", "Smith", null, null, true,
                        LocalDate.of(1998, 6, 15), "Main Street")
        );
        Trainee temporaryTrainee = facade.createTrainee(
                new Trainee(null, "John", "Stinger", null, null, true,
                        LocalDate.of(2000, 3, 10), "Second Street")
        );

        firstTrainee.setAddress("Updated Main Street");
        facade.updateTrainee(firstTrainee.getUsername(), firstTrainee.getPassword(), firstTrainee);

        Training training = facade.addTraining(
                trainer.getUsername(), trainer.getPassword(),
                new Training(null, firstTrainee.getId(), trainer.getId(),
                        "Fitness Session", new TrainingType("Fitness"),
                        LocalDate.now(), 60)
        );

        LOG.info(
                "Created trainer {}, trainee {}, and training {}.",
                trainer.getUsername(),
                firstTrainee.getUsername(),
                training.getName()
        );

        facade.deleteTrainee(temporaryTrainee.getUsername(), temporaryTrainee.getPassword());
        LOG.info("Deleted temporary trainee with id {}.", temporaryTrainee.getId());
    }

}
