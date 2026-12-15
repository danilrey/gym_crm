package com.author.crm.infrastructure.persistence.entity;

import com.author.crm.domain.model.TrainingType;
import com.author.crm.infrastructure.persistence.converter.TrainingTypeConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

@Entity(name = "TrainingType")
@Immutable
@Table(name = "training_types")
public class TrainingTypeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = TrainingTypeConverter.class)
    @Column(name = "training_type_name", nullable = false, unique = true, updatable = false)
    private TrainingType trainingTypeName;

    public Long getId() {
        return id;
    }

    public TrainingType getTrainingTypeName() {
        return trainingTypeName;
    }
}
