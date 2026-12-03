package com.author.crm.service;

public interface AuthenticationService {
    boolean authenticate(String username, String password);

    boolean authenticateTrainee(String username, String password);

    boolean authenticateTrainer(String username, String password);

    void validateTraineeCredentials(String username, String password);

    void validateTrainerCredentials(String username, String password);

    void validateCredentials(String username, String password);
}
