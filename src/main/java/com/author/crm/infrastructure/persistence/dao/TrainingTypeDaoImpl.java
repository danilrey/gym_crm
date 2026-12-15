package com.author.crm.infrastructure.persistence.dao;

import com.author.crm.domain.dao.TrainingTypeDao;
import com.author.crm.domain.model.TrainingType;
import com.author.crm.infrastructure.persistence.entity.TrainingTypeEntity;
import com.author.crm.infrastructure.persistence.mapper.PersistenceMapper;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class TrainingTypeDaoImpl implements TrainingTypeDao {
    private static final String PARAM_TYPE = "type";
    private static final String EXISTS_BY_TYPE_QUERY = """
            SELECT count(tt)
            FROM TrainingType tt
            WHERE tt.trainingTypeName = :type
            """;
    private static final String FIND_ALL_QUERY = "FROM TrainingType tt ORDER BY tt.id";

    private final SessionFactory sessionFactory;

    public TrainingTypeDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Optional<TrainingType> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }

        TrainingTypeEntity trainingTypeEntity = sessionFactory.getCurrentSession().find(TrainingTypeEntity.class, id);

        return Optional.ofNullable(trainingTypeEntity)
                .map(PersistenceMapper::toType);
    }

    @Override
    public boolean existsByType(TrainingType type) {
        if (type == null) {
            return false;
        }

        Long count = sessionFactory.getCurrentSession()
                .createQuery(EXISTS_BY_TYPE_QUERY, Long.class)
                .setParameter(PARAM_TYPE, type)
                .getSingleResult();

        return count != null && count > 0;
    }

    @Override
    public Map<TrainingType, Long> findAllWithIds() {
        List<TrainingTypeEntity> entities = sessionFactory.getCurrentSession()
                .createQuery(FIND_ALL_QUERY, TrainingTypeEntity.class)
                .getResultList();

        Map<TrainingType, Long> result = new LinkedHashMap<>();
        for (TrainingTypeEntity entity : entities) {
            result.put(entity.getTrainingTypeName(), entity.getId());
        }

        return result;
    }
}
