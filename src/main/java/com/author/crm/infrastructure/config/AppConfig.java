package com.author.crm.infrastructure.config;

import org.hibernate.SessionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.hibernate.HibernateTransactionManager;
import org.springframework.orm.jpa.hibernate.LocalSessionFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.util.Properties;

@Configuration
@EnableTransactionManagement
public class AppConfig {

    @Bean
    @DependsOnDatabaseInitialization
    public LocalSessionFactoryBean sessionFactory(
            DataSource dataSource,
            @Value("${gym.hibernate.show-sql:false}") boolean showSql,
            @Value("${gym.hibernate.format-sql:true}") boolean formatSql,
            @Value("${gym.hibernate.hbm2ddl-auto:validate}") String hbm2ddlAuto) {
        LocalSessionFactoryBean sessionFactory = new LocalSessionFactoryBean();
        sessionFactory.setDataSource(dataSource);
        sessionFactory.setPackagesToScan("com.author.crm.infrastructure.persistence.entity");

        Properties hibernateProperties = new Properties();
        hibernateProperties.put("hibernate.show_sql", String.valueOf(showSql));
        hibernateProperties.put("hibernate.format_sql", String.valueOf(formatSql));
        hibernateProperties.put("hibernate.hbm2ddl.auto", hbm2ddlAuto);
        hibernateProperties.put("jakarta.persistence.validation.mode", "none");

        sessionFactory.setHibernateProperties(hibernateProperties);

        return sessionFactory;
    }

    @Bean
    public PlatformTransactionManager transactionManager(SessionFactory sessionFactory) {
        return new HibernateTransactionManager(sessionFactory);
    }

    @Bean
    public TransactionTemplate readOnlyTransactionTemplate(PlatformTransactionManager transactionManager) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setReadOnly(true);

        return template;
    }
}
