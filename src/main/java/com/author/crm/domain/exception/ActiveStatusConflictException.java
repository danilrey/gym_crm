package com.author.crm.domain.exception;

public class ActiveStatusConflictException extends IllegalStateException {
    public ActiveStatusConflictException(String message) {
        super(message);
    }
}
