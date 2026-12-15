package com.author.crm.presentation.config;

import com.author.crm.infrastructure.config.AppConfig;
import jakarta.servlet.Filter;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

public class RestApplicationInitializer extends AbstractAnnotationConfigDispatcherServletInitializer {
    private static final String ROOT_MAPPING = "/";

    @Override
    protected Class<?>[] getRootConfigClasses() {
        return new Class<?>[]{AppConfig.class};
    }

    @Override
    protected Class<?>[] getServletConfigClasses() {
        return new Class<?>[]{RestWebConfiguration.class};
    }

    @Override
    protected String[] getServletMappings() {
        return new String[]{ROOT_MAPPING};
    }

    @Override
    protected Filter[] getServletFilters() {
        return new Filter[]{new RestTransactionFilter()};
    }
}
