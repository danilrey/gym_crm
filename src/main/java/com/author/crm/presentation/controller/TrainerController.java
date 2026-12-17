package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
import com.author.crm.domain.model.TrainerTrainingCriteria;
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
@RequestMapping("/api/trainers")
@Tag(name = "Trainers", description = "Trainer registration, profile management, and trainings")
public class TrainerController {
    private final Facade facade;

    public TrainerController(Facade facade) {
        this.facade = facade;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a trainer and return generated credentials with a JWT Bearer token")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainer profile created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Requested resource not found")
    })
    public RestResponses.Credentials register(@Valid @RequestBody RestRequests.TrainerRegistration request) {
        User createdUser = facade.createTrainer(RestMapper.toTrainer(request), request.specialization()).getUser();
        String token = facade.issueToken(createdUser.getUsername(), UserRole.TRAINER);

        return RestMapper.credentials(createdUser, token);
    }

    @GetMapping
    @Operation(summary = "Get the authenticated trainer profile", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainer resource"),
            @ApiResponse(responseCode = "404", description = "Requested resource not found")
    })
    public RestResponses.TrainerProfile profile(
            @Parameter(description = "Trainer username", required = true)
            @RequestParam("username") @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, username);

        return RestMapper.trainerProfile(facade.selectTrainerProfile(authenticatedUsername));
    }

    @PutMapping
    @Operation(summary = "Update the authenticated trainer profile", description = "Specialization is read-only and is returned in the response.", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainer resource"),
            @ApiResponse(responseCode = "404", description = "Requested resource not found")
    })
    public RestResponses.UpdatedTrainer update(@Valid @RequestBody RestRequests.TrainerUpdate request,
                                                @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, request.username());

        return RestMapper.updatedTrainer(facade.updateTrainer(authenticatedUsername, RestMapper.toTrainer(request)));
    }

    @PatchMapping("/status")
    @Operation(summary = "Change the trainer's active status", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainer resource"),
            @ApiResponse(responseCode = "404", description = "Requested resource not found"),
            @ApiResponse(responseCode = "409", description = "Profile is already in the requested active state")
    })
    public void changeStatus(@Valid @RequestBody RestRequests.StatusChange request,
                             @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();

        facade.requireOwner(authenticatedUsername, request.username());
        facade.activateDeactivateTrainer(authenticatedUsername, request.isActive());
    }

    @GetMapping("/trainings")
    @Operation(summary = "List the trainer's trainings with optional filters", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to access this trainer resource")
    })
    public List<RestResponses.TrainerTraining> trainings(
            @Parameter(description = "Trainer username", required = true)
            @RequestParam("username") @NotBlank @Size(max = COLUMN_LENGTH) String username,
            @Parameter(description = "Filter trainings from date (inclusive, ISO YYYY-MM-DD)")
            @RequestParam(name = "periodFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Filter trainings to date (inclusive, ISO YYYY-MM-DD)")
            @RequestParam(name = "periodTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Filter trainings by trainee name or username")
            @RequestParam(name = "traineeName", required = false) @Size(max = COLUMN_LENGTH) String traineeName,
            @Parameter(hidden = true) Principal principal) {
        String authenticatedUsername = principal.getName();
        facade.requireOwner(authenticatedUsername, username);

        TrainerTrainingCriteria trainingCriteria = new TrainerTrainingCriteria(from, to, traineeName);

        return facade.getTrainerTrainings(authenticatedUsername, trainingCriteria).stream()
                .map(RestMapper::trainerTraining).toList();
    }
}
