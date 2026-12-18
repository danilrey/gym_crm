package com.author.crm.infrastructure.workload;

import com.author.crm.application.workload.TrainerWorkloadEvent;
import com.author.crm.application.workload.WorkloadActionType;

import java.time.LocalDate;

public record WorkloadRequest(
        String trainerUsername,
        String trainerFirstName,
        String trainerLastName,
        boolean isActive,
        LocalDate trainingDate,
        int trainingDuration,
        WorkloadActionType actionType) {

    public static WorkloadRequest from(TrainerWorkloadEvent event) {
        return new WorkloadRequest(
                event.trainerUsername(),
                event.trainerFirstName(),
                event.trainerLastName(),
                event.isActive(),
                event.trainingDate(),
                event.trainingDuration(),
                event.actionType()
        );
    }
}
