package com.author.crm.application.workload;

import com.author.crm.domain.model.Training;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;
import java.util.List;

@Component
public class TrainerWorkloadNotifier {
    private static final Logger LOG = LoggerFactory.getLogger(TrainerWorkloadNotifier.class);

    private final TrainerWorkloadClient workloadClient;

    public TrainerWorkloadNotifier(TrainerWorkloadClient workloadClient) {
        this.workloadClient = workloadClient;
    }

    public void notifyTrainingAdded(Training training) {
        dispatch(List.of(TrainerWorkloadEvent.from(training, WorkloadActionType.ADD)));
    }

    public void notifyTrainingDeleted(Training training) {
        dispatch(List.of(TrainerWorkloadEvent.from(training, WorkloadActionType.DELETE)));
    }

    public void notifyTrainingsDeleted(Collection<Training> trainings) {
        if (trainings == null || trainings.isEmpty()) {
            return;
        }

        List<TrainerWorkloadEvent> events = trainings.stream()
                .map(training -> TrainerWorkloadEvent.from(training, WorkloadActionType.DELETE))
                .toList();

        dispatch(events);
    }

    private void dispatch(List<TrainerWorkloadEvent> events) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            LOG.debug("Deferring {} trainer workload notification(s) until transaction commit", events.size());
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendAll(events);
                }
            });

            return;
        }

        sendAll(events);
    }

    private void sendAll(List<TrainerWorkloadEvent> events) {
        for (TrainerWorkloadEvent event : events) {
            LOG.info("Notifying workload service: action={}, trainer={}, date={}, duration={}",
                    event.actionType(), event.trainerUsername(), event.trainingDate(), event.trainingDuration());
            workloadClient.updateWorkload(event);
        }
    }
}
