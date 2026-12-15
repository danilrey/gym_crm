package com.author.crm.presentation.config;

import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Credentials;
import com.author.crm.presentation.advice.RestExceptionHandler;
import com.author.crm.presentation.controller.AuthenticationController;
import com.author.crm.presentation.controller.TraineeController;
import com.author.crm.presentation.controller.TrainerController;
import com.author.crm.presentation.controller.TrainingController;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.validation.Validator;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

@Configuration(proxyBeanMethods = false)
@EnableWebMvc
@Import({AuthenticationController.class, TraineeController.class, TrainerController.class,
        TrainingController.class, RestExceptionHandler.class})
public class RestWebConfiguration implements WebMvcConfigurer {
    public static LocalValidatorFactoryBean createValidator() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        return validator;
    }

    public static JacksonJsonHttpMessageConverter createJsonConverter() {
        return new JacksonJsonHttpMessageConverter(
                JsonMapper.builder().disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT));
    }

    @Override
    public void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
        builder.withJsonConverter(createJsonConverter());
    }

    @Override
    public Validator getValidator() {
        return createValidator();
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new BasicCredentialsResolver());
    }

    public static final class BasicCredentialsResolver implements HandlerMethodArgumentResolver {
        private static final String BASIC_PREFIX = "Basic ";
        private static final String BASIC_REQUIRED = "Valid HTTP Basic credentials are required";
        private static final char FIELD_SEPARATOR = ':';
        private static final int START_INDEX = 0;
        private static final int SEPARATOR_LENGTH = 1;

        @Override
        public boolean supportsParameter(MethodParameter parameter) {
            return Credentials.class.equals(parameter.getParameterType());
        }

        @Override
        public Credentials resolveArgument(MethodParameter parameter, ModelAndViewContainer container,
                                           NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
            String header = webRequest.getHeader(HttpHeaders.AUTHORIZATION);

            if (header == null || !header.regionMatches(true, START_INDEX, BASIC_PREFIX, START_INDEX, BASIC_PREFIX.length())) {
                throw new AuthenticationException(BASIC_REQUIRED);
            }

            String credentials;

            try {
                byte[] decoded = Base64.getDecoder().decode(header.substring(BASIC_PREFIX.length()));
                credentials = new String(decoded, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException exception) {
                throw new AuthenticationException(BASIC_REQUIRED);
            }

            int separator = credentials.indexOf(FIELD_SEPARATOR);

            if (separator <= START_INDEX) {
                throw new AuthenticationException(BASIC_REQUIRED);
            }

            String username = credentials.substring(START_INDEX, separator);
            String password = credentials.substring(separator + SEPARATOR_LENGTH);

            if (username.isBlank() || password.isBlank()) {
                throw new AuthenticationException(BASIC_REQUIRED);
            }

            return new Credentials(username, password);
        }
    }
}
