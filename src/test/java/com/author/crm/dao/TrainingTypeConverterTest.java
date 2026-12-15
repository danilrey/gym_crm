package com.author.crm.dao;

import com.author.crm.domain.model.TrainingType;
import com.author.crm.infrastructure.persistence.converter.TrainingTypeConverter;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingTypeConverterTest {
    private static final String YOGA = "yoga";
    private static final String YOGA_WITH_SPACE = " Yoga ";
    private static final String YOGA_CAPITALIZED = "YOGA";
    private static final String UNKNOWN = "Unknown";
    private static final String SPACES = "   ";
    private static final String FITNESS = "FITNESS";
    private final TrainingTypeConverter converter = new TrainingTypeConverter();

    @Test
    void convertsEnumToDatabaseValueAndBackStrictly() {
        for (TrainingType type : TrainingType.values()) {
            String dbValue = converter.convertToDatabaseColumn(type);
            assertEquals(type.getDisplayName(), dbValue);
            assertEquals(type, converter.convertToEntityAttribute(dbValue));
        }
    }

    @Test
    void handlesNullAndRejectsNonExactOrUnknownDatabaseValues() {
        assertNull(converter.convertToDatabaseColumn(null));
        assertNull(converter.convertToEntityAttribute(null));
        assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute(YOGA));
        assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute(YOGA_WITH_SPACE));
        assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute(YOGA_CAPITALIZED));
        assertThrows(IllegalArgumentException.class, () -> converter.convertToEntityAttribute(UNKNOWN));
    }

    @Test
    void fromRequestParsesCaseInsensitivelyAndTrims() {
        assertEquals(Optional.of(TrainingType.YOGA), TrainingType.fromRequest(YOGA_WITH_SPACE));
        assertEquals(Optional.of(TrainingType.FITNESS), TrainingType.fromRequest(FITNESS));
        assertTrue(TrainingType.fromRequest(null).isEmpty());
        assertTrue(TrainingType.fromRequest(SPACES).isEmpty());
        assertTrue(TrainingType.fromRequest(UNKNOWN).isEmpty());
    }
}
