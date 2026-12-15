package com.author.crm.presentation.controller;

import com.author.crm.application.facade.Facade;
import com.author.crm.domain.model.Credentials;
import com.author.crm.presentation.dto.RestRequests;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Login verification and password management endpoints")
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class AuthenticationController {
    private final Facade facade;

    public AuthenticationController(Facade facade) {
        this.facade = facade;
    }

    @GetMapping("/login")
    @Operation(summary = "Verify trainee or trainer credentials",
            security = @SecurityRequirement(name = "basicAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Credentials verified"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials")
    })
    public void login(@Parameter(hidden = true) Credentials credentials) {
        facade.login(credentials.username(), credentials.password());
    }

    @PutMapping("/password")
    @Operation(summary = "Change the password using the current password")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload"),
            @ApiResponse(responseCode = "401", description = "Invalid or missing credentials")
    })
    public void changePassword(@Valid @RequestBody RestRequests.PasswordChange request) {
        facade.changePassword(RestMapper.toCredentials(request), request.newPassword());
    }
}
