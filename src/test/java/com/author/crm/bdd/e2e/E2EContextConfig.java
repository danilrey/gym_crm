package com.author.crm.bdd.e2e;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ContextConfiguration;

@CucumberContextConfiguration
@ContextConfiguration(classes = E2EContextConfig.EmptyConfig.class)
public class E2EContextConfig {

    @Configuration
    static class EmptyConfig {
    }
}
