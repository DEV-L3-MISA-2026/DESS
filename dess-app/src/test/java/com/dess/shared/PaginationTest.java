package com.dess.shared;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour le modèle de pagination et filtrage REST (Issue #64).
 */
class PaginationTest
{
    @Test
    @DisplayName("PageRequest applique les valeurs par défaut si non spécifiées ou invalides")
    void pageRequest_applique_valeurs_par_defaut()
    {
        PageRequest defaults = PageRequest.defaults();
        assertEquals(1, defaults.page());
        assertEquals(20, defaults.size());
        assertNull(defaults.filter());
        assertNull(defaults.sortBy());
        assertEquals("ASC", defaults.sortDirection());

        // Valeurs négatives ou nulles corrigées automatiquement
        PageRequest clamped = new PageRequest(-5, 0, "   ", "", "invalid");
        assertEquals(1, clamped.page(), "La page minimale est 1");
        assertEquals(20, clamped.size(), "La taille par défaut est 20");
        assertNull(clamped.filter(), "Un filtre vide doit être converti en null");
        assertNull(clamped.sortBy());
        assertEquals("ASC", clamped.sortDirection());

        // Taille maximale plafonnée à 100
        PageRequest large = PageRequest.of(1, 500);
        assertEquals(100, large.size(), "La taille maximale doit être plafonnée à 100");
    }

    @Test
    @DisplayName("PageRequest calcule correctement l'offset et la limite SQL")
    void pageRequest_calcule_offset_et_limit()
    {
        PageRequest page1 = PageRequest.of(1, 20);
        assertEquals(0, page1.offset(), "Page 1 doit démarrer à l'offset 0");
        assertEquals(20, page1.limit());

        PageRequest page2 = PageRequest.of(2, 20);
        assertEquals(20, page2.offset(), "Page 2 avec taille 20 démarre à l'offset 20");

        PageRequest page3 = PageRequest.of(3, 10);
        assertEquals(20, page3.offset(), "Page 3 avec taille 10 démarre à l'offset 20");
        assertEquals(10, page3.limit());
    }

    @Test
    @DisplayName("PageResponse calcule correctement les pages totales et les drapeaux de navigation")
    void pageResponse_calcule_metadonnees_de_pagination()
    {
        PageRequest request = PageRequest.of(1, 10);
        List<String> items = List.of("A", "B", "C");

        // 25 éléments au total avec des pages de 10 -> 3 pages totales
        PageResponse<String> response = PageResponse.of(items, request, 25);

        assertEquals(1, response.page());
        assertEquals(10, response.size());
        assertEquals(25, response.totalElements());
        assertEquals(3, response.totalPages(), "25 éléments par pages de 10 donnent 3 pages");
        assertTrue(response.hasNext(), "Il doit y avoir une page suivante sur la page 1");
        assertFalse(response.hasPrevious(), "Il ne doit pas y avoir de page précédente sur la première page");
        assertEquals(items, response.items());
    }

    @Test
    @DisplayName("PageResponse sur la dernière page a un précédent mais pas de suivant")
    void pageResponse_sur_derniere_page()
    {
        PageRequest request = PageRequest.of(3, 10);
        List<String> items = List.of("U", "V", "W", "X", "Y");

        PageResponse<String> response = PageResponse.of(items, request, 25);

        assertEquals(3, response.page());
        assertEquals(3, response.totalPages());
        assertFalse(response.hasNext(), "La dernière page n'a pas de page suivante");
        assertTrue(response.hasPrevious(), "La page 3 a des pages précédentes");
    }

    @Test
    @DisplayName("PageResponse vide gère correctement un total d'éléments de 0")
    void pageResponse_vide()
    {
        PageRequest request = PageRequest.defaults();
        PageResponse<String> emptyResponse = PageResponse.empty(request);

        assertTrue(emptyResponse.items().isEmpty());
        assertEquals(0, emptyResponse.totalElements());
        assertEquals(1, emptyResponse.totalPages());
        assertFalse(emptyResponse.hasNext());
        assertFalse(emptyResponse.hasPrevious());
    }

    @Test
    @DisplayName("PageResponse protège l'immutabilité de sa liste d'éléments")
    void pageResponse_garantit_immutabilite()
    {
        PageResponse<String> response = PageResponse.of(List.of("1", "2"), PageRequest.defaults(), 2);
        assertThrows(UnsupportedOperationException.class, () -> response.items().add("3"));
    }
}
