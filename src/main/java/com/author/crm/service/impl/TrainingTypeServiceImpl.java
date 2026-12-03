package com.author.crm.service.impl;

import com.author.crm.dao.TrainingTypeDao;
import com.author.crm.model.TrainingType;
import com.author.crm.service.TrainingTypeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TrainingTypeServiceImpl implements TrainingTypeService {
    private static final Logger LOG = LoggerFactory.getLogger(TrainingTypeServiceImpl.class);
    private static final String TYPE_NOT_FOUND_TEMPLATE = "Training type does not exist: %s";
    private static final String TYPE_IDENTIFIER_REQUIRED = "Training type id or name is required";

    private final TrainingTypeDao dao;

    public TrainingTypeServiceImpl(TrainingTypeDao dao) {
        this.dao = dao;
    }

    @Override
    public TrainingType getExistingTrainingType(TrainingType reference) {
        if (reference == null) {
            LOG.warn("Cannot resolve training type: reference is null");

            throw new IllegalArgumentException(TYPE_IDENTIFIER_REQUIRED);
        }

        if (reference.getId() != null) {
            Long id = reference.getId();

            return dao.findById(id)
                    .orElseThrow(() -> notFound(id));
        }

        String name = reference.getTrainingTypeName();

        if (name != null && !name.isBlank()) {
            return dao.findByName(name)
                    .orElseThrow(() -> notFound(name));
        }

        LOG.warn("Cannot resolve training type: reference has neither id nor name");

        throw new IllegalArgumentException(TYPE_IDENTIFIER_REQUIRED);
    }

    private IllegalArgumentException notFound(Object identifier) {
        LOG.warn("Training type not found: {}", identifier);

        return new IllegalArgumentException(TYPE_NOT_FOUND_TEMPLATE.formatted(identifier));
    }
}
