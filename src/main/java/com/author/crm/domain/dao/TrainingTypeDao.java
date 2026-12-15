package com.author.crm.domain.dao;

import com.author.crm.domain.model.TrainingType;

import java.util.Map;
import java.util.Optional;

public interface TrainingTypeDao {
    Optional<TrainingType> findById(Long id);

    boolean existsByType(TrainingType type);

    Map<TrainingType, Long> findAllWithIds();
}
