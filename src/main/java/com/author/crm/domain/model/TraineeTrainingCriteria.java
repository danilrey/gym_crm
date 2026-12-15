package com.author.crm.domain.model;

import java.time.LocalDate;

public record TraineeTrainingCriteria(LocalDate fromDate, LocalDate toDate, String trainerName, TrainingType trainingType) {
}
