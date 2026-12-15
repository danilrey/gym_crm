package com.author.crm.application.service.impl;

import com.author.crm.application.service.TrainingTypeService;
import com.author.crm.domain.dao.TrainingTypeDao;
import com.author.crm.domain.exception.ResourceNotFoundException;
import com.author.crm.domain.exception.ValidationException;
import com.author.crm.domain.model.TrainingType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@Transactional(readOnly = true)
public class TrainingTypeServiceImpl implements TrainingTypeService {
    private static final Logger LOG = LoggerFactory.getLogger(TrainingTypeServiceImpl.class);
    private static final String TYPE_NOT_FOUND_TEMPLATE = "Training type does not exist: %s";
    private static final String TYPE_REQUIRED = "Training type is required";

    private final TrainingTypeDao dao;

    public TrainingTypeServiceImpl(TrainingTypeDao dao) {
        this.dao = dao;
    }

    @Override
    public TrainingType getById(Long id) {
        if (id == null) {
            LOG.warn("Cannot resolve training type: id is null");

            throw new ValidationException(TYPE_REQUIRED);
        }

        return dao.findById(id)
                .orElseThrow(() -> notFound(id));
    }

    @Override
    public TrainingType requireExisting(TrainingType type) {
        if (type == null) {
            LOG.warn("Cannot resolve training type: value is null");

            throw new ValidationException(TYPE_REQUIRED);
        }

        if (!dao.existsByType(type)) {
            throw notFound(type.getDisplayName());
        }

        return type;
    }

    @Override
    public Map<TrainingType, Long> selectAllWithIds() {
        return dao.findAllWithIds();
    }

    private ResourceNotFoundException notFound(Object identifier) {
        LOG.warn("Training type not found: {}", identifier);

        return new ResourceNotFoundException(TYPE_NOT_FOUND_TEMPLATE.formatted(identifier));
    }
}
