package com.author.crm.presentation.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.Ordered;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import tools.jackson.databind.DeserializationFeature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RestWebConfigurationTest {
    private final RestWebConfiguration configuration = new RestWebConfiguration();

    @Test
    void configuresValidatorJsonConverterAndTransactionFilterRegistration() {
        assertInstanceOf(LocalValidatorFactoryBean.class, configuration.getValidator());

        JacksonJsonHttpMessageConverter converter = RestWebConfiguration.createJsonConverter();
        assertFalse(converter.getMapper().isEnabled(DeserializationFeature.ACCEPT_FLOAT_AS_INT));

        HttpMessageConverters.ServerBuilder builder = mock(HttpMessageConverters.ServerBuilder.class);
        configuration.configureMessageConverters(builder);
        verify(builder).withJsonConverter(any(JacksonJsonHttpMessageConverter.class));

        FilterRegistrationBean<RestTransactionFilter> registration = configuration.restTransactionFilterRegistration();
        assertInstanceOf(RestTransactionFilter.class, registration.getFilter());
        assertEquals(Ordered.HIGHEST_PRECEDENCE, registration.getOrder());
    }
}
