package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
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
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@Tag(name = "Trainings", description = "Training creation and training type catalog endpoints")
public class TrainingController {
    private final Facade facade;

    public TrainingController(Facade facade) {
        this.facade = facade;
    }

    @PostMapping("/api/trainings")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add training using the trainer's specialization", description = "Allowed only for the authenticated trainer specified in trainerUsername.", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Training created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not the trainer specified in the request"),
            @ApiResponse(responseCode = "404", description = "Trainer or trainee not found")
    })
    public void create(@Valid @RequestBody RestRequests.TrainingCreation request,
                       @Parameter(hidden = true) Principal principal) {
        facade.addTraining(principal.getName(), RestMapper.toTraining(request));
    }

    @GetMapping("/api/training-types")
    @Operation(summary = "List the available training types", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operation completed successfully"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials")
    })
    public List<RestResponses.TrainingTypeReference> trainingTypes() {
        return RestMapper.trainingTypes(facade.getTrainingTypes());
    }
}
