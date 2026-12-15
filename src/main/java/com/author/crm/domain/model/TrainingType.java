package com.author.crm.domain.model;

import java.util.Arrays;
import java.util.Optional;

public enum TrainingType {
    FITNESS("Fitness"),
    YOGA("Yoga"),
    ZUMBA("Zumba"),
    STRENGTH("Strength"),
    RESISTANCE("Resistance");

    private static final String UNKNOWN_DATABASE_VALUE_TEMPLATE = "Unknown training type value in database: %s";

    private final String displayName;

    TrainingType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static TrainingType fromDatabaseValue(String value) {
        for (TrainingType type : values()) {
            if (type.displayName.equals(value)) {
                return type;
            }
        }

        throw new IllegalArgumentException(UNKNOWN_DATABASE_VALUE_TEMPLATE.formatted(value));
    }

    public static Optional<TrainingType> fromRequest(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String normalized = value.trim();

        return Arrays.stream(values())
                .filter(type -> type.displayName.equalsIgnoreCase(normalized)
                        || type.name().equalsIgnoreCase(normalized))
                .findFirst();
    }
}
