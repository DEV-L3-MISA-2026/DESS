package com.dess.platform;

import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Endpoint de santé (Health check) de l'application.
 *
 * Accessible sur : GET /api/health
 * Utilité : Permet à Mikajy (DevOps), aux autres membres de l'équipe
 * et aux outils de surveillance de vérifier que l'application répond bien.
 *
 * Commentaire pour les développeurs :
 * Les annotations @Tag, @Operation et @APIResponse permettent à OpenAPI
 * de documenter cet endpoint avec Swagger.
 */
@Path("/health")
@Tag(name = "Health")
public class HealthResource
{
    private static final Logger LOGGER =
            Logger.getLogger(HealthResource.class.getName());

    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public HealthResource()
    {
    }

    HealthResource(EntityManager entityManager)
    {
        this.entityManager = entityManager;
    }

    public HealthCheckResult checkHealth()
    {
        try
        {
            entityManager.createNativeQuery("SELECT 1").getSingleResult();

            return new HealthCheckResult(
                    200,
                    Map.of("status", "UP"));
        }
        catch (PersistenceException exception)
        {
            LOGGER.log(
                    Level.SEVERE,
                    "PostgreSQL health check failed",
                    exception);

            return new HealthCheckResult(
                    503,
                    Map.of("status", "DOWN"));
        }
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(
        summary = "Vérifier la santé du serveur",
        description = "Interroge PostgreSQL et confirme que le serveur est disponible."
    )
    @APIResponse(
        responseCode = "200",
        description = "Le serveur et PostgreSQL sont disponibles",
        content = @Content(mediaType = MediaType.APPLICATION_JSON)
    )
    @APIResponse(
        responseCode = "503",
        description = "PostgreSQL est indisponible"
    )
    public Response check()
    {
        HealthCheckResult result = checkHealth();

        return Response.status(result.status())
                .entity(result.body())
                .build();
    }

    public record HealthCheckResult(int status, Map<String, String> body)
    {
    }
}
