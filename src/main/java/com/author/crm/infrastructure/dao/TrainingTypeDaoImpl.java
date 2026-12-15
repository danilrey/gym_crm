package com.author.crm.infrastructure.dao;

import com.author.crm.dao.TrainingTypeDao;
import com.author.crm.infrastructure.entity.TrainingTypeEntity;
import com.author.crm.model.TrainingType;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TrainingTypeDaoImpl implements TrainingTypeDao {
    private static final String PARAM_NAME = "name";
    private static final String FIND_BY_NAME_QUERY = """
            FROM TrainingType tt
            WHERE lower(tt.trainingTypeName) = lower(:name)
            """;
    private static final String FIND_ALL_QUERY = "FROM TrainingType";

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
    public Optional<TrainingType> findByName(String name) {
        if (name == null) {
            return Optional.empty();
        }

        Optional<TrainingTypeEntity> trainingTypeEntity = sessionFactory.getCurrentSession().createQuery(FIND_BY_NAME_QUERY, TrainingTypeEntity.class)
                .setParameter(PARAM_NAME, name.trim())
                .uniqueResultOptional();

        return trainingTypeEntity
                .map(PersistenceMapper::toType);
    }

    @Override
    public List<TrainingType> findAll() {
        List<TrainingTypeEntity> trainingTypeEntities = sessionFactory.getCurrentSession().createQuery(FIND_ALL_QUERY, TrainingTypeEntity.class).getResultList();

        return trainingTypeEntities.stream()
                .map(PersistenceMapper::toType)
                .toList();
    }
}
