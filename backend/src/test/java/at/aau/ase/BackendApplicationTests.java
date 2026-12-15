package at.aau.ase;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Starts the full application context against a real PostgreSQL (Testcontainers),
 * which also verifies that all Flyway migrations apply cleanly.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class BackendApplicationTests {

    @Test
    void contextLoadsAndMigrationsApply() {
    }
}
