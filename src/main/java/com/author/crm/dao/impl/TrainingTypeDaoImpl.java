package com.author.crm.dao.impl;

import com.author.crm.dao.TrainingTypeDao;
import com.author.crm.model.TrainingType;
import org.hibernate.SessionFactory;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    public TrainingTypeDaoImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Optional<TrainingType> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(sessionFactory.getCurrentSession().find(TrainingType.class, id));
    }

    @Override
    public Optional<TrainingType> findByName(String name) {
        if (name == null) {
            return Optional.empty();
        }

        return sessionFactory.getCurrentSession().createQuery(FIND_BY_NAME_QUERY, TrainingType.class)
                .setParameter(PARAM_NAME, name.trim())
                .uniqueResultOptional();
    }

    @Override
    public List<TrainingType> findAll() {
        return sessionFactory.getCurrentSession().createQuery(FIND_ALL_QUERY, TrainingType.class).getResultList();
    }
}
