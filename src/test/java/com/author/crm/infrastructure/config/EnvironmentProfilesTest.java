package com.author.crm.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvironmentProfilesTest {
    private static final String BASE_PROPERTIES = "application.properties";
    private static final String PROFILE_FILE_TEMPLATE = "application-%s.properties";
    private static final String LOCAL_PROFILE = "local";
    private static final String DEV_PROFILE = "dev";
    private static final String STG_PROFILE = "stg";
    private static final String PROD_PROFILE = "prod";
    private static final List<String> REQUIRED_PROFILES = List.of(LOCAL_PROFILE, DEV_PROFILE, STG_PROFILE, PROD_PROFILE);
    private static final String KEY_DEFAULT_PROFILE = "spring.profiles.default";
    private static final String KEY_EXPOSURE_INCLUDE = "management.endpoints.web.exposure.include";
    private static final String KEY_FLYWAY_ENABLED = "spring.flyway.enabled";
    private static final String KEY_FLYWAY_LOCATIONS = "spring.flyway.locations";
    private static final String EXPECTED_FLYWAY_LOCATIONS = "classpath:db/migration";
    private static final String SCHEMA_MIGRATION = "db/migration/V1__init_schema.sql";
    private static final String SEED_MIGRATION = "db/migration/V2__seed_training_types.sql";
    private static final String KEY_DATASOURCE_URL = "spring.datasource.url";
    private static final String KEY_DATASOURCE_DRIVER = "spring.datasource.driver-class-name";
    private static final String KEY_DATASOURCE_USERNAME = "spring.datasource.username";
    private static final String KEY_HIKARI_POOL_NAME = "spring.datasource.hikari.pool-name";
    private static final String KEY_HIKARI_MAX_POOL_SIZE = "spring.datasource.hikari.maximum-pool-size";
    private static final String KEY_HIBERNATE_DDL = "gym.hibernate.hbm2ddl-auto";
    private static final String ENDPOINT_HEALTH = "health";
    private static final String ENDPOINT_PROMETHEUS = "prometheus";
    private static final String H2_DRIVER = "org.h2.Driver";
    private static final String POSTGRES_DRIVER = "org.postgresql.Driver";

    @Test
    void baseConfigurationDefinesDefaultLocalProfileActuatorAndFlyway() throws IOException {
        Properties base = loadProperties(BASE_PROPERTIES);

        assertEquals(LOCAL_PROFILE, base.getProperty(KEY_DEFAULT_PROFILE));
        String exposed = base.getProperty(KEY_EXPOSURE_INCLUDE);
        assertNotNull(exposed);
        assertTrue(exposed.contains(ENDPOINT_HEALTH));
        assertTrue(exposed.contains(ENDPOINT_PROMETHEUS));
        assertEquals(Boolean.TRUE.toString(), base.getProperty(KEY_FLYWAY_ENABLED));
        assertEquals(EXPECTED_FLYWAY_LOCATIONS, base.getProperty(KEY_FLYWAY_LOCATIONS));
        assertTrue(new ClassPathResource(SCHEMA_MIGRATION).exists());
        assertTrue(new ClassPathResource(SEED_MIGRATION).exists());
    }

    @ParameterizedTest
    @MethodSource("profileDrivers")
    void profileDefinesRequiredDatabaseAndHibernateProperties(String profile, String expectedDriver) throws IOException {
        Properties props = loadProfile(profile);
        String url = props.getProperty(KEY_DATASOURCE_URL);

        assertNotNull(url);
        assertFalse(url.isBlank());
        assertEquals(expectedDriver, props.getProperty(KEY_DATASOURCE_DRIVER));
        assertNotNull(props.getProperty(KEY_DATASOURCE_USERNAME));
        assertNotNull(props.getProperty(KEY_HIKARI_POOL_NAME));
        assertNotNull(props.getProperty(KEY_HIKARI_MAX_POOL_SIZE));
        assertNotNull(props.getProperty(KEY_HIBERNATE_DDL));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            KEY_DATASOURCE_URL,
            KEY_DATASOURCE_USERNAME,
            KEY_HIKARI_POOL_NAME,
            KEY_HIKARI_MAX_POOL_SIZE
    })
    void databasePropertyIsDistinctAcrossAllProfiles(String propertyKey) {
        long distinctCount = REQUIRED_PROFILES.stream()
                .map(profile -> {
                    Properties result;

                    try {
                        result = loadProfile(profile);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }

                    return result.getProperty(propertyKey);
                })
                .distinct()
                .count();

        assertEquals(REQUIRED_PROFILES.size(), distinctCount);
    }

    private static Stream<Arguments> profileDrivers() {
        return Stream.of(
                Arguments.of(LOCAL_PROFILE, H2_DRIVER),
                Arguments.of(DEV_PROFILE, POSTGRES_DRIVER),
                Arguments.of(STG_PROFILE, POSTGRES_DRIVER),
                Arguments.of(PROD_PROFILE, POSTGRES_DRIVER)
        );
    }

    private static Properties loadProfile(String profile) throws IOException {
        return loadProperties(PROFILE_FILE_TEMPLATE.formatted(profile));
    }

    private static Properties loadProperties(String resourcePath) throws IOException {
        ClassPathResource resource = new ClassPathResource(resourcePath);

        assertTrue(resource.exists());

        Properties properties = new Properties();

        try (InputStream inputStream = resource.getInputStream()) {
            properties.load(inputStream);
        }

        return properties;
    }
}
