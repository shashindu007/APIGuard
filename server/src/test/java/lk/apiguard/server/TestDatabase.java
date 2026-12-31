package lk.apiguard.server;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Starts a real PostgreSQL in Docker for the tests. Testcontainers removes it afterwards. */
@TestConfiguration(proxyBeanMethods = false)
public class TestDatabase {

    /** "static": all test classes share one database, so each test must use its own email. */
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.7");

    /** @ServiceConnection gives the address and password of this container to Spring. */
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return POSTGRES;
    }
}
