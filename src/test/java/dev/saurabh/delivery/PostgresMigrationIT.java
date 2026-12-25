package dev.saurabh.delivery;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import dev.saurabh.delivery.service.ReleaseService;
import dev.saurabh.delivery.api.CreateReleaseRequest;
import static org.junit.jupiter.api.Assertions.*;

/** Real Postgres + Flyway. Skipped automatically when Docker is unavailable (local honesty). */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PostgresMigrationIT {
    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
    }

    @Autowired ReleaseService service;

    @Test void flywaySchemaSupportsCreateAndStart() {
        var created = service.create(new CreateReleaseRequest(
            "checkout", "staging", "sha256:it", "5,25,50,100", null, null, null, null, null, null));
        var started = service.start(created.id());
        assertEquals(5, started.trafficPercent());
    }
}
