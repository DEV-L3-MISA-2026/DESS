package com.dess.security.web.controller;

import com.dess.security.application.AuthenticationService;
import com.dess.security.application.LoginResult;
import com.dess.security.domain.Role;
import com.dess.security.domain.UserAccount;
import com.dess.security.web.SessionUser;
import com.dess.shared.ApiError;
import com.dess.shared.i18n.Messages;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * REST controller for authentication.
 *
 * Endpoints :
 *   POST /api/auth/login  — connexion (crée une session HTTP)
 *   POST /api/auth/logout — déconnexion (invalide la session)
 *
 * Utilité : Permet à l'utilisateur de se connecter et de se déconnecter.
 * La session HTTP retournée (cookie) est ensuite vérifiée par SecurityFilter.
 *
 * Commentaire pour les développeurs :
 * Les annotations @Tag, @Operation, @APIResponse et @Schema permettent de documenter
 * précisément ces endpoints dans OpenAPI (Swagger) pour les développeurs du frontend.
 */
@Path("/auth")
@Tag(name = "Auth", description = "Authentification et gestion de session utilisateur")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource
{
    @Inject
    private AuthenticationService authenticationService;

    @Inject
    private com.dess.security.application.UserManagementService userManagementService;

    @Context
    private HttpServletRequest httpRequest;

    // DTO simple pour la requête de connexion avec documentation OpenAPI
    @Schema(description = "Identifiants de connexion")
    public record LoginRequest(
        @Schema(description = "Nom d'utilisateur", example = "admin", required = true)
        String username,
        @Schema(description = "Mot de passe", example = "admin123", required = true)
        String password
    ) {}

    // DTO simple pour la modification du mot de passe
    @Schema(description = "Demande de modification du mot de passe pour le compte connecté")
    public record ChangePasswordRequest(
        @Schema(description = "Mot de passe actuel", example = "ancienPass123", required = true)
        String currentPassword,
        @Schema(description = "Nouveau mot de passe (au moins 6 caractères)", example = "nouveauPass123", required = true)
        String newPassword
    ) {}

    // DTO simple pour la réponse en cas de succès avec documentation OpenAPI
    @Schema(description = "Informations sur le compte connecté")
    public record LoginResponse(
        @Schema(description = "Nom d'utilisateur", example = "admin")
        String username,
        @Schema(description = "Nom affiché", example = "Administrateur")
        String displayName,
        @Schema(description = "Liste des codes de rôles", example = "[\"ADMIN\"]")
        Set<String> roles
    ) {}

    public record LogoutResponse(String message)
    {
    }

    public record MessageResponse(String message)
    {
    }

    public AuthResource()
    {
    }

    public AuthResource(AuthenticationService authenticationService)
    {
        this.authenticationService = authenticationService;
    }

    public AuthResource(AuthenticationService authenticationService,
                        HttpServletRequest httpRequest)
    {
        this.authenticationService = authenticationService;
        this.httpRequest = httpRequest;
    }

    public AuthResource(AuthenticationService authenticationService,
                        com.dess.security.application.UserManagementService userManagementService,
                        HttpServletRequest httpRequest)
    {
        this.authenticationService = authenticationService;
        this.userManagementService = userManagementService;
        this.httpRequest = httpRequest;
    }

    @POST
    @Path("/login")
    @Operation(
        summary = "Connexion utilisateur",
        description = "Authentifie un utilisateur avec son nom et mot de passe, et crée une session HTTP."
    )
    @APIResponse(
        responseCode = "200",
        description = "Authentification réussie",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = LoginResponse.class))
    )
    @APIResponse(
        responseCode = "400",
        description = "Nom d'utilisateur ou mot de passe manquant",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ApiError.class))
    )
    @APIResponse(
        responseCode = "401",
        description = "Identifiants invalides",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ApiError.class))
    )
    public Response login(LoginRequest request) {
        if (request == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError("INVALID_INPUT",
                            Messages.get("login.required")))
                    .build();
        }

        LoginResult result = authenticationService.login(request.username(),
                request.password(), httpRequest == null ? null : httpRequest.getRemoteAddr());

        switch (result.status())
        {
            case BLOCKED:
                return Response.status(429)
                        .entity(new ApiError("TOO_MANY_ATTEMPTS",
                                Messages.get("login.tooMany")))
                        .build();
            case MISSING:
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity(new ApiError("INVALID_INPUT",
                                Messages.get("login.required")))
                        .build();
            case INVALID:
                return Response.status(Response.Status.UNAUTHORIZED)
                        .entity(new ApiError("UNAUTHORIZED",
                                Messages.get("login.invalid")))
                        .build();
            case SUCCESS:
                break;
        }

        UserAccount authenticated = result.account();

        if (httpRequest != null)
        {
            SessionUser.establish(httpRequest, authenticated);
        }

        Set<String> roleCodes = authenticated.roles().stream()
                .map(Role::code)
                .collect(Collectors.toSet());

        return Response.ok(new LoginResponse(authenticated.username(),
                authenticated.displayName(), roleCodes)).build();
    }

    @POST
    @Path("/logout")
    @Operation(
        summary = "Déconnexion utilisateur",
        description = "Invalide la session HTTP de l'utilisateur actuellement connecté."
    )
    @APIResponse(
        responseCode = "200",
        description = "Déconnexion réussie"
    )
    public Response logout() {
        // Récupérer la session existante sans en créer une nouvelle
        HttpSession session = httpRequest != null ? httpRequest.getSession(false) : null;

        if (session != null)
        {
            session.invalidate();
        }

        return Response.ok(new LogoutResponse(Messages.get("api.signedOut"))).build();
    }

    @POST
    @Path("/password")
    @Operation(
        summary = "Changement de mot de passe",
        description = "Permet à l'utilisateur actuellement authentifié de changer son mot de passe en fournissant l'ancien."
    )
    @APIResponse(
        responseCode = "200",
        description = "Mot de passe modifié avec succès"
    )
    @APIResponse(
        responseCode = "400",
        description = "Mot de passe actuel incorrect ou format du nouveau mot de passe invalide",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ApiError.class))
    )
    @APIResponse(
        responseCode = "401",
        description = "Session non connectée",
        content = @Content(mediaType = MediaType.APPLICATION_JSON, schema = @Schema(implementation = ApiError.class))
    )
    public Response changePassword(ChangePasswordRequest request)
    {
        HttpSession session = httpRequest != null ? httpRequest.getSession(false) : null;
        SessionUser user = session != null ? (SessionUser) session.getAttribute(SessionUser.SESSION_ATTRIBUTE) : null;

        if (user == null)
        {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ApiError("UNAUTHORIZED",
                            Messages.get("api.passwordSignedOut")))
                    .build();
        }

        if (request == null || request.currentPassword() == null || request.newPassword() == null)
        {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError("INVALID_INPUT",
                            Messages.get("api.passwordRequired")))
                    .build();
        }

        try
        {
            userManagementService.changeOwnPassword(user.getId(), request.currentPassword(), request.newPassword());
            return Response.ok(new MessageResponse(Messages.get("api.passwordChanged"))).build();
        }
        catch (IllegalArgumentException e)
        {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError("INVALID_INPUT",
                            Messages.get("api.passwordInvalid")))
                    .build();
        }
    }
}
