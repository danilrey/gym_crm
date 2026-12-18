package com.author.crm.bdd.component;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@CucumberContextConfiguration
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "eureka.client.enabled=false",
                "spring.cloud.discovery.enabled=false",
                "spring.kafka.admin.auto-create=false",
                "spring.kafka.admin.fail-fast=false",
                "spring.datasource.url=jdbc:h2:mem:gym_crm_bdd_component;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
        }
)
@AutoConfigureMockMvc
@ActiveProfiles("local")
public class ComponentTestSpringConfig {

    @MockitoBean
    private KafkaTemplate<String, String> kafkaTemplate;
}
