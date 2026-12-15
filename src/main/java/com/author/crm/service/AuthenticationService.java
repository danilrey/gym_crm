package com.author.crm.service;

import com.author.crm.model.Credentials;

public interface AuthenticationService {
    boolean authenticate(Credentials credentials);

    boolean authenticateTrainee(Credentials credentials);

    boolean authenticateTrainer(Credentials credentials);

    void validateTraineeCredentials(Credentials credentials);

    void validateTrainerCredentials(Credentials credentials);

    void validateCredentials(Credentials credentials);
}
