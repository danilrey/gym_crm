package com.author.crm.bdd.integration;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

@CucumberContextConfiguration
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "eureka.client.enabled=false",
                "spring.cloud.discovery.enabled=false",
                "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
                "gym.workload.kafka.partitions=1",
                "gym.workload.kafka.replicas=1",
                "spring.datasource.url=jdbc:h2:mem:gym_crm_bdd_integration;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
        }
)
@EmbeddedKafka(
        partitions = 1,
        topics = {"trainer-workload-events", "trainer-workload-events.dlt"}
)
@AutoConfigureMockMvc
@ActiveProfiles("local")
public class KafkaIntegrationSpringConfig {
}
