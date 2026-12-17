package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
import com.author.crm.presentation.dto.RestRequests;
import com.author.crm.presentation.dto.RestResponses;
import com.author.crm.presentation.mapper.RestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Login, logout, and password management endpoints")
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class AuthenticationController {
    private final Facade facade;

    public AuthenticationController(Facade facade) {
        this.facade = facade;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate trainee or trainer and issue a JWT Bearer token")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authenticated and JWT token issued"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "429", description = "Account temporarily locked due to too many failed login attempts")
    })
    public RestResponses.AuthToken login(@Valid @RequestBody RestRequests.Login request) {
        return RestMapper.authToken(facade.login(request.username(), request.password()));
    }

    @PutMapping("/password")
    @Operation(summary = "Change the password using the current password",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials"),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not allowed to change this account's password")
    })
    public void changePassword(@Valid @RequestBody RestRequests.PasswordChange request,
                               @Parameter(hidden = true) Principal principal) {
        facade.requireOwner(principal.getName(), request.username());
        facade.changePassword(RestMapper.toCredentials(request), request.newPassword());
    }
}
