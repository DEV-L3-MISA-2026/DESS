package com.dess.platform;

import java.lang.reflect.Proxy;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.Query;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthResourceTest
{
    @Test
    void healthReturnsStatusUp()
    {
        Query query = queryReturning(1);
        HealthResource resource =
                new HealthResource(entityManagerReturning(query));

        HealthResource.HealthCheckResult result = resource.checkHealth();

        assertEquals(200, result.status());
        assertEquals(Map.of("status", "UP"), result.body());
    }

    @Test
    void healthReturnsStatusDownWhenDatabaseIsUnavailable()
    {
        Query query = (Query) Proxy.newProxyInstance(
                Query.class.getClassLoader(),
                new Class<?>[] { Query.class },
                (proxy, method, arguments) -> {
                    if ("getSingleResult".equals(method.getName()))
                    {
                        throw new PersistenceException("Database unavailable");
                    }

                    return null;
                });

        HealthResource resource =
                new HealthResource(entityManagerReturning(query));

        HealthResource.HealthCheckResult result = resource.checkHealth();

        assertEquals(503, result.status());
        assertEquals(Map.of("status", "DOWN"), result.body());
    }

    private static Query queryReturning(Object result)
    {
        return (Query) Proxy.newProxyInstance(
                Query.class.getClassLoader(),
                new Class<?>[] { Query.class },
                (proxy, method, arguments) -> {
                    if ("getSingleResult".equals(method.getName()))
                    {
                        return result;
                    }

                    return null;
                });
    }

    private static EntityManager entityManagerReturning(Query query)
    {
        return (EntityManager) Proxy.newProxyInstance(
                EntityManager.class.getClassLoader(),
                new Class<?>[] { EntityManager.class },
                (proxy, method, arguments) -> {
                    if ("createNativeQuery".equals(method.getName()))
                    {
                        return query;
                    }

                    return null;
                });
    }
}
