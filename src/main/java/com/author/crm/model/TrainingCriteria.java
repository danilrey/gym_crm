package com.author.crm.model;

import java.time.LocalDate;

public record TrainingCriteria(LocalDate fromDate, LocalDate toDate, String trainerName, String trainingTypeName) {}
