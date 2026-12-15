package com.author.crm.presentation.config;

import com.author.crm.domain.exception.AuthenticationException;
import com.author.crm.domain.model.Credentials;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import tools.jackson.databind.DeserializationFeature;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RestWebConfigurationTest {
    private static final String HANDLE_METHOD = "handle";
    private static final int CREDENTIALS_PARAM_INDEX = 0;
    private static final int OTHER_PARAM_INDEX = 1;
    private static final int EXPECTED_RESOLVER_COUNT = 1;
    private static final int FIRST_INDEX = 0;
    private static final String CREDENTIALS_WITH_COLONS = "Ada.Smith:pass:with:colons";
    private static final String USERNAME_VALUE = "Ada.Smith";
    private static final String PASSWORD_WITH_COLONS = "pass:with:colons";
    private static final String LOWERCASE_BASIC_PREFIX = "basic ";
    private static final String BASIC_PREFIX = "Basic ";
    private static final String BEARER_HEADER = "Bearer token";
    private static final String MALFORMED_BASIC_HEADER = "Basic !!!not-base64!!!";
    private static final String NO_COLON_RAW = "no-colon-separator";
    private static final String MISSING_USERNAME_RAW = ":passwordOnly";
    private static final String BLANK_USERNAME_RAW = "   :password";
    private static final String BLANK_PASSWORD_RAW = "Ada.Smith:   ";

    private final RestWebConfiguration configuration = new RestWebConfiguration();
    private final RestWebConfiguration.BasicCredentialsResolver resolver = new RestWebConfiguration.BasicCredentialsResolver();
    private final MethodParameter credentialsParameter = mock(MethodParameter.class);

    @Test
    void supportsOnlyCredentialsParameterType() throws Exception {
        Method method = SampleHandler.class.getDeclaredMethod(HANDLE_METHOD, Credentials.class, String.class);

        assertTrue(resolver.supportsParameter(new MethodParameter(method, CREDENTIALS_PARAM_INDEX)));
        assertFalse(resolver.supportsParameter(new MethodParameter(method, OTHER_PARAM_INDEX)));
    }

    @Test
    void resolvesValidBasicHeaderIncludingColonsInPassword() {
        String encoded = Base64.getEncoder().encodeToString(CREDENTIALS_WITH_COLONS.getBytes(StandardCharsets.UTF_8));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, LOWERCASE_BASIC_PREFIX + encoded);

        Credentials resolved = resolver.resolveArgument(credentialsParameter, null, new ServletWebRequest(request), null);

        assertEquals(USERNAME_VALUE, resolved.username());
        assertEquals(PASSWORD_WITH_COLONS, resolved.password());
    }

    @Test
    void rejectsMissingMalformedOrIncompleteBasicHeader() {
        assertThrows(AuthenticationException.class, () -> resolveHeader(null));
        assertThrows(AuthenticationException.class, () -> resolveHeader(BEARER_HEADER));
        assertThrows(AuthenticationException.class, () -> resolveHeader(MALFORMED_BASIC_HEADER));
        assertThrows(AuthenticationException.class, () -> resolveRaw(NO_COLON_RAW));
        assertThrows(AuthenticationException.class, () -> resolveRaw(MISSING_USERNAME_RAW));
        assertThrows(AuthenticationException.class, () -> resolveRaw(BLANK_USERNAME_RAW));
        assertThrows(AuthenticationException.class, () -> resolveRaw(BLANK_PASSWORD_RAW));
    }

    @Test
    void configuresValidatorJsonConverterAndArgumentResolvers() {
        List<HandlerMethodArgumentResolver> resolvers = new ArrayList<>();
        configuration.addArgumentResolvers(resolvers);

        assertEquals(EXPECTED_RESOLVER_COUNT, resolvers.size());
        assertInstanceOf(RestWebConfiguration.BasicCredentialsResolver.class, resolvers.get(FIRST_INDEX));
        assertInstanceOf(LocalValidatorFactoryBean.class, configuration.getValidator());

        JacksonJsonHttpMessageConverter converter = RestWebConfiguration.createJsonConverter();
        assertFalse(converter.getMapper().isEnabled(DeserializationFeature.ACCEPT_FLOAT_AS_INT));

        HttpMessageConverters.ServerBuilder builder = mock(HttpMessageConverters.ServerBuilder.class);
        configuration.configureMessageConverters(builder);
        verify(builder).withJsonConverter(any(JacksonJsonHttpMessageConverter.class));
    }

    private void resolveRaw(String raw) {
        String encoded = Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
        resolveHeader(BASIC_PREFIX + encoded);
    }

    private void resolveHeader(String header) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (header != null) {
            request.addHeader(HttpHeaders.AUTHORIZATION, header);
        }
        resolver.resolveArgument(credentialsParameter, null, new ServletWebRequest(request), null);
    }

    static class SampleHandler {
        void handle(Credentials credentials, String other) {
        }
    }
}
