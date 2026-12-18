package com.author.crm.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public final class RestRequests {
    public static final int COLUMN_LENGTH = 255;
    private static final int REGISTRATION_NAME_LENGTH = 120;
    private static final String REGISTRATION_NAME_PATTERN = "[^:\\p{Cntrl}]+";
    private static final String REGISTRATION_NAME_MESSAGE = "must not contain a colon or control characters";

    private RestRequests() {
    }

    @Schema(description = "Request payload for trainee registration")
    public record TraineeRegistration(
            @Schema(description = "Trainee first name", example = "Ada")
            @NotBlank @Size(max = REGISTRATION_NAME_LENGTH)
            @Pattern(regexp = REGISTRATION_NAME_PATTERN, message = REGISTRATION_NAME_MESSAGE) String firstName,
            @Schema(description = "Trainee last name", example = "Smith")
            @NotBlank @Size(max = REGISTRATION_NAME_LENGTH)
            @Pattern(regexp = REGISTRATION_NAME_PATTERN, message = REGISTRATION_NAME_MESSAGE) String lastName,
            @Schema(description = "Trainee date of birth", example = "1998-06-15")
            @PastOrPresent LocalDate dateOfBirth,
            @Schema(description = "Trainee address", example = "Main Street 10")
            @Size(max = COLUMN_LENGTH) String address) {
    }

    @Schema(description = "Request payload for trainer registration")
    public record TrainerRegistration(
            @Schema(description = "Trainer first name", example = "John")
            @NotBlank @Size(max = REGISTRATION_NAME_LENGTH)
            @Pattern(regexp = REGISTRATION_NAME_PATTERN, message = REGISTRATION_NAME_MESSAGE) String firstName,
            @Schema(description = "Trainer last name", example = "Doe")
            @NotBlank @Size(max = REGISTRATION_NAME_LENGTH)
            @Pattern(regexp = REGISTRATION_NAME_PATTERN, message = REGISTRATION_NAME_MESSAGE) String lastName,
            @Schema(description = "Training type identifier", example = "1")
            @NotNull @Positive Long specialization) {
    }

    @Schema(description = "Request payload for user login")
    public record Login(
            @Schema(description = "Account username", example = "Ada.Smith")
            @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Schema(description = "Account password")
            @NotBlank @Size(max = COLUMN_LENGTH) String password) {
    }

    @Schema(description = "Request payload for changing password")
    public record PasswordChange(
            @Schema(description = "Account username", example = "Ada.Smith")
            @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Schema(description = "Current password")
            @NotBlank @Size(max = COLUMN_LENGTH) String oldPassword,
            @Schema(description = "New password")
            @NotBlank @Size(max = COLUMN_LENGTH) String newPassword) {
    }

    @Schema(description = "Request payload for updating a trainee profile")
    public record TraineeUpdate(
            @Schema(description = "Trainee username (immutable)", example = "Ada.Smith")
            @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Schema(description = "Trainee first name", example = "Ada")
            @NotBlank @Size(max = COLUMN_LENGTH) String firstName,
            @Schema(description = "Trainee last name", example = "Smith")
            @NotBlank @Size(max = COLUMN_LENGTH) String lastName,
            @Schema(description = "Trainee date of birth", example = "1998-06-15")
            @PastOrPresent LocalDate dateOfBirth,
            @Schema(description = "Trainee address", example = "Main Street 10")
            @Size(max = COLUMN_LENGTH) String address,
            @Schema(description = "Active flag", example = "true")
            @NotNull Boolean isActive) {
    }

    @Schema(description = "Request payload for updating a trainer profile")
    public record TrainerUpdate(
            @Schema(description = "Trainer username (immutable)", example = "John.Doe")
            @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Schema(description = "Trainer first name", example = "John")
            @NotBlank @Size(max = COLUMN_LENGTH) String firstName,
            @Schema(description = "Trainer last name", example = "Doe")
            @NotBlank @Size(max = COLUMN_LENGTH) String lastName,
            @Schema(description = "Trainer specialization reference (read-only)", accessMode = Schema.AccessMode.READ_ONLY)
            Long specialization,
            @Schema(description = "Active flag", example = "true")
            @NotNull Boolean isActive) {
    }

    @Schema(description = "Trainer username reference")
    public record TrainerAssignment(
            @Schema(description = "Trainer username", example = "John.Doe")
            @NotBlank @Size(max = COLUMN_LENGTH) String trainerUsername) {
    }

    @Schema(description = "Request payload for replacing a trainee's assigned trainers")
    public record TrainerListUpdate(
            @Schema(description = "Trainee username", example = "Ada.Smith")
            @NotBlank @Size(max = COLUMN_LENGTH) String traineeUsername,
            @Schema(description = "Assigned trainers list")
            @NotNull List<@NotNull @Valid TrainerAssignment> trainers) {
    }

    @Schema(description = "Request payload for creating a training session")
    public record TrainingCreation(
            @Schema(description = "Trainee username", example = "Ada.Smith")
            @NotBlank @Size(max = COLUMN_LENGTH) String traineeUsername,
            @Schema(description = "Trainer username", example = "John.Doe")
            @NotBlank @Size(max = COLUMN_LENGTH) String trainerUsername,
            @Schema(description = "Training session name", example = "Morning Yoga")
            @NotBlank @Size(max = COLUMN_LENGTH) String trainingName,
            @Schema(description = "Training session date", example = "2026-06-15")
            @NotNull LocalDate trainingDate,
            @Schema(description = "Training duration in minutes", example = "60")
            @NotNull @Positive Integer trainingDuration) {
    }

    @Schema(description = "Request payload for activating or deactivating a profile")
    public record StatusChange(
            @Schema(description = "Account username", example = "Ada.Smith")
            @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Schema(description = "Target active status", example = "false")
            @NotNull Boolean isActive) {
    }
}
