package com.dess.shared;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.Objects;

/**
 * Modèle de requête de pagination et filtrage pour les API REST (Issue #64).
 *
 * <p>Définit le numéro de page, le nombre d'éléments par page, ainsi que les
 * critères optionnels de recherche et de tri.</p>
 *
 * <p>Convention : la première page est la page 1 (1-based).</p>
 */
@Schema(description = "Paramètres de pagination et de filtrage pour les requêtes de liste")
public record PageRequest(
        @Schema(description = "Numéro de la page (commence à 1)", example = "1", defaultValue = "1")
        int page,

        @Schema(description = "Nombre d'éléments par page (max 100)", example = "20", defaultValue = "20")
        int size,

        @Schema(description = "Terme de recherche / filtre textuel optionnel", example = "Dupont")
        String filter,

        @Schema(description = "Champ sur lequel effectuer le tri", example = "name")
        String sortBy,

        @Schema(description = "Direction du tri (ASC ou DESC)", example = "ASC", defaultValue = "ASC")
        String sortDirection
)
{
    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    /**
     * Constructeur compact avec validation et valeurs par défaut protectrices.
     */
    public PageRequest
    {
        if (page < 1)
        {
            page = DEFAULT_PAGE;
        }

        if (size < 1)
        {
            size = DEFAULT_SIZE;
        }
        else if (size > MAX_SIZE)
        {
            size = MAX_SIZE;
        }

        sortDirection = (sortDirection != null && sortDirection.equalsIgnoreCase("DESC"))
                ? "DESC"
                : "ASC";

        filter = (filter != null && !filter.isBlank()) ? filter.trim() : null;
        sortBy = (sortBy != null && !sortBy.isBlank()) ? sortBy.trim() : null;
    }

    /**
     * Crée une requête avec la pagination par défaut (page 1, 20 éléments).
     */
    public static PageRequest defaults()
    {
        return new PageRequest(DEFAULT_PAGE, DEFAULT_SIZE, null, null, "ASC");
    }

    /**
     * Crée une requête simple spécifiant la page et la taille.
     */
    public static PageRequest of(int page, int size)
    {
        return new PageRequest(page, size, null, null, "ASC");
    }

    /**
     * Crée une requête avec page, taille et filtre de recherche.
     */
    public static PageRequest of(int page, int size, String filter)
    {
        return new PageRequest(page, size, filter, null, "ASC");
    }

    /**
     * Crée une requête complète avec pagination, filtre et tri.
     */
    public static PageRequest of(int page, int size, String filter, String sortBy, String sortDirection)
    {
        return new PageRequest(page, size, filter, sortBy, sortDirection);
    }

    /**
     * Calcule le décalage (offset SQL) à utiliser pour les requêtes en base.
     * Exemple : page 1 -> offset 0 ; page 2 avec size 20 -> offset 20.
     */
    public int offset()
    {
        return (page - 1) * size;
    }

    /**
     * Nombre maximum d'éléments à récupérer (limit SQL).
     */
    public int limit()
    {
        return size;
    }
}
