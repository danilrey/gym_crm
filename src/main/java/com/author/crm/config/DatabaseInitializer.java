package com.author.crm.config;

import com.author.crm.dao.TrainingTypeDao;
import com.author.crm.model.TrainingType;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Component
public class DatabaseInitializer implements InitializingBean {
    private static final Logger LOG = LoggerFactory.getLogger(DatabaseInitializer.class);
    private static final List<String> DEFAULT_TYPES = List.of("Fitness", "Yoga", "Zumba", "Strength", "Resistance");

    private final TrainingTypeDao trainingTypeDao;
    private final SessionFactory sessionFactory;
    private final PlatformTransactionManager transactionManager;

    @Autowired
    public DatabaseInitializer(TrainingTypeDao trainingTypeDao,
                               SessionFactory sessionFactory,
                               PlatformTransactionManager transactionManager) {
        this.trainingTypeDao = trainingTypeDao;
        this.sessionFactory = sessionFactory;
        this.transactionManager = transactionManager;
    }

    @Override
    public void afterPropertiesSet() {
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        transactionTemplate.execute(status -> {
            initialize();

            return null;
        });
    }

    public void initialize() {
        LOG.info("Initializing constant training types in database");

        for (String typeName : DEFAULT_TYPES) {
            if (trainingTypeDao.findByName(typeName).isEmpty()) {
                sessionFactory.getCurrentSession().persist(new TrainingType(typeName));
                LOG.info("Pre-populated constant training type: {}", typeName);
            }
        }
    }
}
