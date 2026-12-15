package com.author.crm.infrastructure.persistence.converter;

import com.author.crm.domain.model.TrainingType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class TrainingTypeConverter implements AttributeConverter<TrainingType, String> {
    @Override
    public String convertToDatabaseColumn(TrainingType attribute) {
        return attribute == null ? null : attribute.getDisplayName();
    }

    @Override
    public TrainingType convertToEntityAttribute(String dbData) {
        return dbData == null ? null : TrainingType.fromDatabaseValue(dbData);
    }
}
