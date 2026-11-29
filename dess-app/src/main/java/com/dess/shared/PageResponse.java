package com.dess.shared;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Enveloppe standard pour les réponses paginées des API REST (Issue #64).
 *
 * <p>Contient la liste des éléments de la page demandée ainsi que les métadonnées
 * nécessaires au frontend pour afficher les contrôles de pagination.</p>
 *
 * @param <T> type des éléments contenus dans la page
 */
@Schema(description = "Résultat d'une requête paginée contenant les éléments et les métadonnées")
public record PageResponse<T>(
        @Schema(description = "Liste des éléments pour la page courante")
        List<T> items,

        @Schema(description = "Numéro de la page courante (1-based)", example = "1")
        int page,

        @Schema(description = "Nombre d'éléments par page", example = "20")
        int size,

        @Schema(description = "Nombre total d'éléments existants", example = "42")
        long totalElements,

        @Schema(description = "Nombre total de pages disponibles", example = "3")
        int totalPages,

        @Schema(description = "Indique s'il existe une page suivante", example = "true")
        boolean hasNext,

        @Schema(description = "Indique s'il existe une page précédente", example = "false")
        boolean hasPrevious
)
{
    public PageResponse
    {
        items = (items == null) ? List.of() : List.copyOf(items);
    }

    /**
     * Construit une réponse paginée à partir des éléments, de la requête et du nombre total.
     *
     * @param items liste des éléments de la page
     * @param request requête de pagination correspondante
     * @param totalElements nombre total d'éléments disponibles
     * @param <T> type des éléments
     * @return une instance de PageResponse
     */
    public static <T> PageResponse<T> of(List<T> items, PageRequest request, long totalElements)
    {
        Objects.requireNonNull(request, "request ne doit pas être null");

        int safeSize = Math.max(1, request.size());
        int safePage = Math.max(1, request.page());
        long safeTotal = Math.max(0, totalElements);

        int totalPages = (safeTotal == 0)
                ? 1
                : (int) Math.ceil((double) safeTotal / safeSize);

        boolean hasNext = safePage < totalPages;
        boolean hasPrevious = safePage > 1;

        return new PageResponse<>(
                items,
                safePage,
                safeSize,
                safeTotal,
                totalPages,
                hasNext,
                hasPrevious
        );
    }

    /**
     * Crée une réponse paginée vide.
     */
    public static <T> PageResponse<T> empty(PageRequest request)
    {
        return of(List.of(), request, 0);
    }
}
