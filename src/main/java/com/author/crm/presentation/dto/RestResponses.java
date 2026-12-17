package com.author.crm.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public final class RestResponses {
    private RestResponses() {
    }

    @Schema(description = "Generated user credentials and JWT Bearer token")
    public record Credentials(
            @Schema(description = "Generated username", example = "Ada.Smith") String username,
            @Schema(description = "Generated password", example = "aB3dE6gH9j") String password,
            @Schema(description = "JWT access token") String token,
            @Schema(description = "Token type", example = "Bearer") String tokenType) {
    }

    @Schema(description = "JWT Bearer authentication token")
    public record AuthToken(
            @Schema(description = "JWT access token") String token,
            @Schema(description = "Token type", example = "Bearer") String tokenType) {
    }

    @Schema(description = "Training type catalog item")
    public record TrainingTypeReference(
            @Schema(description = "Training type identifier", example = "1") Long trainingTypeId,
            @Schema(description = "Training type name", example = "Fitness") String trainingType) {
    }

    @Schema(description = "Summary of a trainer assigned to or available for a trainee")
    public record TrainerSummary(
            @Schema(description = "Trainer username", example = "John.Doe") String trainerUsername,
            @Schema(description = "Trainer first name", example = "John") String trainerFirstName,
            @Schema(description = "Trainer last name", example = "Doe") String trainerLastName,
            @Schema(description = "Trainer specialization", example = "Yoga") String trainerSpecialization) {
    }

    @Schema(description = "Summary of a trainee assigned to a trainer")
    public record TraineeSummary(
            @Schema(description = "Trainee username", example = "Ada.Smith") String traineeUsername,
            @Schema(description = "Trainee first name", example = "Ada") String traineeFirstName,
            @Schema(description = "Trainee last name", example = "Smith") String traineeLastName) {
    }

    @Schema(description = "Trainee profile details")
    public record TraineeProfile(
            @Schema(description = "First name", example = "Ada") String firstName,
            @Schema(description = "Last name", example = "Smith") String lastName,
            @Schema(description = "Date of birth", example = "1998-06-15") LocalDate dateOfBirth,
            @Schema(description = "Address", example = "Main Street 10") String address,
            @Schema(description = "Active status", example = "true") boolean isActive,
            @Schema(description = "Assigned trainers") List<TrainerSummary> trainers) {
    }

    @Schema(description = "Updated trainee profile details")
    public record UpdatedTrainee(
            @Schema(description = "Username", example = "Ada.Smith") String username,
            @Schema(description = "First name", example = "Ada") String firstName,
            @Schema(description = "Last name", example = "Smith") String lastName,
            @Schema(description = "Date of birth", example = "1998-06-15") LocalDate dateOfBirth,
            @Schema(description = "Address", example = "Main Street 10") String address,
            @Schema(description = "Active status", example = "true") boolean isActive,
            @Schema(description = "Assigned trainers") List<TrainerSummary> trainers) {
    }

    @Schema(description = "Trainer profile details")
    public record TrainerProfile(
            @Schema(description = "First name", example = "John") String firstName,
            @Schema(description = "Last name", example = "Doe") String lastName,
            @Schema(description = "Trainer specialization", example = "Yoga") String specialization,
            @Schema(description = "Active status", example = "true") boolean isActive,
            @Schema(description = "Assigned trainees") List<TraineeSummary> trainees) {
    }

    @Schema(description = "Updated trainer profile details")
    public record UpdatedTrainer(
            @Schema(description = "Username", example = "John.Doe") String username,
            @Schema(description = "First name", example = "John") String firstName,
            @Schema(description = "Last name", example = "Doe") String lastName,
            @Schema(description = "Trainer specialization", example = "Yoga") String specialization,
            @Schema(description = "Active status", example = "true") boolean isActive,
            @Schema(description = "Assigned trainees") List<TraineeSummary> trainees) {
    }

    @Schema(description = "Training item returned for a trainee")
    public record TraineeTraining(
            @Schema(description = "Training name", example = "Morning Yoga") String trainingName,
            @Schema(description = "Training date", example = "2026-06-15") LocalDate trainingDate,
            @Schema(description = "Training type", example = "Yoga") String trainingType,
            @Schema(description = "Training duration in minutes", example = "60") int trainingDuration,
            @Schema(description = "Trainer full name", example = "John Doe") String trainerName) {
    }

    @Schema(description = "Training item returned for a trainer")
    public record TrainerTraining(
            @Schema(description = "Training name", example = "Morning Yoga") String trainingName,
            @Schema(description = "Training date", example = "2026-06-15") LocalDate trainingDate,
            @Schema(description = "Training type", example = "Yoga") String trainingType,
            @Schema(description = "Training duration in minutes", example = "60") int trainingDuration,
            @Schema(description = "Trainee full name", example = "Ada Smith") String traineeName) {
    }
}
