package com.author.crm.infrastructure.config;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.orm.jpa.hibernate.HibernateTransactionManager;
import org.springframework.orm.jpa.hibernate.LocalSessionFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class AppConfigTest {
    private static final String HBM2DDL_VALIDATE = "validate";
    private static final String KEY_SHOW_SQL = "hibernate.show_sql";
    private static final String KEY_FORMAT_SQL = "hibernate.format_sql";
    private static final String KEY_HBM2DDL_AUTO = "hibernate.hbm2ddl.auto";
    private static final String KEY_VALIDATION_MODE = "jakarta.persistence.validation.mode";
    private static final String EXPECTED_NONE = "none";

    private final AppConfig appConfig = new AppConfig();

    @Test
    void buildsSessionFactoryWithConfiguredHibernateProperties() {
        DataSource dataSource = mock(DataSource.class);

        LocalSessionFactoryBean factoryBean = appConfig.sessionFactory(
                dataSource, true, false, HBM2DDL_VALIDATE);
        Properties hibernateProps = factoryBean.getHibernateProperties();

        assertEquals(Boolean.TRUE.toString(), hibernateProps.getProperty(KEY_SHOW_SQL));
        assertEquals(Boolean.FALSE.toString(), hibernateProps.getProperty(KEY_FORMAT_SQL));
        assertEquals(HBM2DDL_VALIDATE, hibernateProps.getProperty(KEY_HBM2DDL_AUTO));
        assertEquals(EXPECTED_NONE, hibernateProps.getProperty(KEY_VALIDATION_MODE));
    }

    @Test
    void buildsHibernateTransactionManagerAndReadOnlyTemplate() {
        SessionFactory sessionFactory = mock(SessionFactory.class);

        PlatformTransactionManager manager = appConfig.transactionManager(sessionFactory);
        assertInstanceOf(HibernateTransactionManager.class, manager);

        TransactionTemplate template = appConfig.readOnlyTransactionTemplate(manager);
        assertTrue(template.isReadOnly());
        assertNotNull(template.getTransactionManager());
    }
}
