package com.author.crm.application.workload;

import com.author.crm.domain.model.Trainee;
import com.author.crm.domain.model.Trainer;
import com.author.crm.domain.model.Training;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.domain.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadNotifierTest {
    private static final String TRAINER_USERNAME = "John.Doe";
    private static final String TRAINER_FIRST_NAME = "John";
    private static final String TRAINER_LAST_NAME = "Doe";
    private static final LocalDate TRAINING_DATE = LocalDate.of(2026, 6, 15);
    private static final int TRAINING_DURATION = 60;

    @Mock
    private TrainerWorkloadClient workloadClient;

    @InjectMocks
    private TrainerWorkloadNotifier notifier;

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void dispatchesAddEventImmediatelyWhenNoTransactionSynchronizationIsActive() {
        Training training = sampleTraining(TRAINING_DATE, TRAINING_DURATION);

        notifier.notifyTrainingAdded(training);

        ArgumentCaptor<TrainerWorkloadEvent> captor = ArgumentCaptor.forClass(TrainerWorkloadEvent.class);
        verify(workloadClient).updateWorkload(captor.capture());

        TrainerWorkloadEvent event = captor.getValue();
        assertEquals(TRAINER_USERNAME, event.trainerUsername());
        assertEquals(TRAINER_FIRST_NAME, event.trainerFirstName());
        assertEquals(TRAINER_LAST_NAME, event.trainerLastName());
        assertTrue(event.isActive());
        assertEquals(TRAINING_DATE, event.trainingDate());
        assertEquals(TRAINING_DURATION, event.trainingDuration());
        assertEquals(WorkloadActionType.ADD, event.actionType());
    }

    @Test
    void dispatchesDeleteEventForSingleAndMultipleTrainings() {
        Training first = sampleTraining(TRAINING_DATE, TRAINING_DURATION);
        Training second = sampleTraining(TRAINING_DATE.plusDays(1), 45);

        notifier.notifyTrainingDeleted(first);
        notifier.notifyTrainingsDeleted(List.of(first, second));
        notifier.notifyTrainingsDeleted(List.of());
        notifier.notifyTrainingsDeleted(null);

        ArgumentCaptor<TrainerWorkloadEvent> captor = ArgumentCaptor.forClass(TrainerWorkloadEvent.class);
        verify(workloadClient, org.mockito.Mockito.times(3)).updateWorkload(captor.capture());
        assertTrue(captor.getAllValues().stream().allMatch(e -> e.actionType() == WorkloadActionType.DELETE));
    }

    @Test
    void defersDispatchUntilTransactionCommit() {
        TransactionSynchronizationManager.initSynchronization();
        Training training = sampleTraining(TRAINING_DATE, TRAINING_DURATION);

        notifier.notifyTrainingAdded(training);

        verifyNoInteractions(workloadClient);

        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        assertEquals(1, synchronizations.size());
        synchronizations.get(0).afterCommit();

        verify(workloadClient).updateWorkload(TrainerWorkloadEvent.from(training, WorkloadActionType.ADD));
    }

    @Test
    void doesNotDispatchWhenTransactionRollsBack() {
        TransactionSynchronizationManager.initSynchronization();
        Training training = sampleTraining(TRAINING_DATE, TRAINING_DURATION);

        notifier.notifyTrainingDeleted(training);

        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        synchronizations.get(0).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        verifyNoInteractions(workloadClient);
    }

    private static Training sampleTraining(LocalDate date, int duration) {
        Trainee trainee = new Trainee(1L);
        trainee.setUser(new User("Ada", "Smith", "Ada.Smith", "pass", true));

        Trainer trainer = new Trainer(2L);
        trainer.setUser(new User(TRAINER_FIRST_NAME, TRAINER_LAST_NAME, TRAINER_USERNAME, "pass", true));

        return new Training(10L, trainee, trainer, "Morning Yoga", TrainingType.YOGA, date, duration);
    }
}
