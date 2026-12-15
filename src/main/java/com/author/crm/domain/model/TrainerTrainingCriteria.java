package com.author.crm.domain.model;

import java.time.LocalDate;

public record TrainerTrainingCriteria(LocalDate fromDate, LocalDate toDate, String traineeName) {
}
