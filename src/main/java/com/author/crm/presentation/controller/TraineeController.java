package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
import com.author.crm.domain.model.TraineeTrainingCriteria;
import com.author.crm.domain.model.User;
import com.author.crm.domain.model.UserRole;
import com.author.crm.presentation.dto.RestRequests;
import com.author.crm.presentation.dto.RestResponses;
import com.author.crm.presentation.mapper.RestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import static com.author.crm.presentation.dto.RestRequests.COLUMN_LENGTH;

@RestController
@RequestMapping("/api/trainees")
@Tag(name = "Trainees", description = "Trainee registration, profile management, trainer assignment, and trainings")
public class TraineeController {
    private final Facade facade;

    public TraineeController(Facade facade) {
        this.facade = facade;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a trainee and return generated credentials with a JWT Bearer token")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainee profile created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed")
    })
    public RestResponses.Credentials register(@Valid @RequestBody RestRequests.TraineeRegistration request) {
        User createdUser = facade.createTrainee(RestMapper.toTrainee(request)).getUser();
        String token = facade.issueToken(createdUser.getUsername(), UserRole.TRAINEE);

        return RestMapper.credentials(createdUser, token);
    }

    @GetMapping
    @Operation(summary = "Get the authenticated trainee profile", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainee resource"),
            @ApiResponse(responseCode = "404", description = "Requested resource not found")
    })
    public RestResponses.TraineeProfile profile(
            @Parameter(description = "Trainee username", required = true)
            @RequestParam("username") @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, username);

        return RestMapper.traineeProfile(facade.selectTraineeProfile(authenticatedUsername));
    }

    @PutMapping
    @Operation(summary = "Update the authenticated trainee profile", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainee resource"),
            @ApiResponse(responseCode = "404", description = "Requested resource not found")
    })
    public RestResponses.UpdatedTrainee update(@Valid @RequestBody RestRequests.TraineeUpdate request,
                                               @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, request.username());

        return RestMapper.updatedTrainee(facade.updateTrainee(authenticatedUsername, RestMapper.toTrainee(request)));
    }

    @DeleteMapping
    @Operation(summary = "Delete the authenticated trainee and their trainings", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainee resource"),
            @ApiResponse(responseCode = "404", description = "Requested resource not found")
    })
    public void delete(
            @Parameter(description = "Trainee username", required = true)
            @RequestParam("username") @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, username);
        facade.deleteTrainee(authenticatedUsername);
    }

    @PatchMapping("/status")
    @Operation(summary = "Change the trainee's active status", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainee resource"),
            @ApiResponse(responseCode = "404", description = "Requested resource not found"),
            @ApiResponse(responseCode = "409", description = "Profile is already in the requested active state")
    })
    public void changeStatus(@Valid @RequestBody RestRequests.StatusChange request,
                             @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, request.username());
        facade.activateDeactivateTrainee(authenticatedUsername, request.isActive());
    }

    @GetMapping("/trainers/unassigned")
    @Operation(summary = "List active trainers available for assignment to the trainee", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainee resource")
    })
    public List<RestResponses.TrainerSummary> unassignedTrainers(
            @Parameter(description = "Trainee username", required = true)
            @RequestParam("username") @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, username);

        return RestMapper.trainers(facade.getUnassignedTrainersForTrainee(authenticatedUsername));
    }

    @PutMapping("/trainers")
    @Operation(summary = "Replace the trainee's trainer list", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainee resource"),
            @ApiResponse(responseCode = "404", description = "Requested resource not found")
    })
    public List<RestResponses.TrainerSummary> replaceTrainers(@Valid @RequestBody RestRequests.TrainerListUpdate request,
                                                             @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, request.traineeUsername());

        return RestMapper.trainers(facade.updateTraineeTrainersList(authenticatedUsername,
                RestMapper.toTrainerUsernames(request)));
    }

    @GetMapping("/trainings")
    @Operation(summary = "List the trainee's trainings with optional filters", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainee resource")
    })
    public List<RestResponses.TraineeTraining> trainings(
            @Parameter(description = "Trainee username", required = true)
            @RequestParam("username") @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Parameter(description = "Filter trainings from date (inclusive, ISO YYYY-MM-DD)")
            @RequestParam(name = "periodFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Filter trainings to date (inclusive, ISO YYYY-MM-DD)")
            @RequestParam(name = "periodTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Filter trainings by trainer name or username")
            @RequestParam(name = "trainerName", required = false) @Size(max = COLUMN_LENGTH) String trainerName,
            @Parameter(description = "Filter trainings by training type name")
            @RequestParam(name = "trainingType", required = false) @Size(max = COLUMN_LENGTH) String trainingType,
            @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, username);

        TraineeTrainingCriteria trainingCriteria = new TraineeTrainingCriteria(
                from,
                to,
                trainerName,
                RestMapper.toTrainingType(trainingType)
        );

        return facade.getTraineeTrainings(authenticatedUsername, trainingCriteria).stream()
                .map(RestMapper::traineeTraining).toList();
    }
}
