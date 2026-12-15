package com.author.crm.application.service;

import com.author.crm.domain.model.Credentials;

public interface AuthenticationService {
    boolean authenticate(Credentials credentials);

    boolean authenticateTrainee(Credentials credentials);

    boolean authenticateTrainer(Credentials credentials);

    void validateTraineeCredentials(Credentials credentials);

    void validateTrainerCredentials(Credentials credentials);

    void validateCredentials(Credentials credentials);
}
