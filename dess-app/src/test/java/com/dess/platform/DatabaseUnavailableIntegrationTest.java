package com.dess.platform;

import java.util.HashMap;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.dess.PostgresTestImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Tag("container")
@Testcontainers(disabledWithoutDocker = true)
class DatabaseUnavailableIntegrationTest
{
    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(PostgresTestImage.NAME)
                    .withDatabaseName("dess_test")
                    .withUsername("dess")
                    .withPassword("dess");

    private static EntityManagerFactory entityManagerFactory;

    @BeforeAll
    static void startEntityManager()
    {
        Map<String, Object> properties = new HashMap<>();
        properties.put(
                "jakarta.persistence.jdbc.url",
                POSTGRES.getJdbcUrl());
        properties.put(
                "jakarta.persistence.jdbc.user",
                POSTGRES.getUsername());
        properties.put(
                "jakarta.persistence.jdbc.password",
                POSTGRES.getPassword());
        properties.put(
                "jakarta.persistence.jdbc.driver",
                "org.postgresql.Driver");

        entityManagerFactory =
                Persistence.createEntityManagerFactory(
                        "academicTestPU",
                        properties);
    }

    @AfterAll
    static void closeEntityManager()
    {
        if (entityManagerFactory != null)
        {
            entityManagerFactory.close();
        }
    }

    @Test
    void databaseUnavailableReturnsSafeServiceUnavailableResponse()
    {
        try (EntityManager entityManager =
                     entityManagerFactory.createEntityManager())
        {
            HealthResource resource =
                    new HealthResource(entityManager);

            HealthResource.HealthCheckResult availableResult =
                    resource.checkHealth();
            assertEquals(200, availableResult.status());
            assertEquals(
                    Map.of("status", "UP"),
                    availableResult.body());

            POSTGRES.stop();

            HealthResource.HealthCheckResult unavailableResult =
                    resource.checkHealth();

            assertEquals(503, unavailableResult.status());
            assertEquals(
                    Map.of("status", "DOWN"),
                    unavailableResult.body());

            String response = unavailableResult.body().toString();
            assertFalse(response.contains("jdbc"));
            assertFalse(response.contains("postgresql"));
            assertFalse(response.contains("Database unavailable"));
        }
    }
}
