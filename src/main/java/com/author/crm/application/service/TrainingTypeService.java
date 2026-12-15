package com.author.crm.application.service;

import com.author.crm.domain.model.TrainingType;

import java.util.Map;

public interface TrainingTypeService {
    TrainingType getById(Long id);

    TrainingType requireExisting(TrainingType type);

    Map<TrainingType, Long> selectAllWithIds();
}
