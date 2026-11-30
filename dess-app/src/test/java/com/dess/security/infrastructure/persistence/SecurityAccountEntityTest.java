package com.dess.security.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Tests unitaires simples pour l'entité JPA SecurityAccountEntity.
 */
class SecurityAccountEntityTest
{
    @Test
    void createsEntityWithAllFields()
    {
        SecurityAccountEntity entity = new SecurityAccountEntity(
                "usr-1", "admin", "Admin User", "hash123", true, "ADMIN,PROFESSOR");

        assertEquals("usr-1", entity.getId());
        assertEquals("admin", entity.getUsername());
        assertEquals("Admin User", entity.getDisplayName());
        assertEquals("hash123", entity.getPasswordHash());
        assertTrue(entity.isActive());
        assertEquals("ADMIN,PROFESSOR", entity.getRoles());
    }

    @Test
    void handlesNullRolesGracefully()
    {
        SecurityAccountEntity entity = new SecurityAccountEntity(
                "usr-2", "prof", "Professor", "hash456", false, null);

        assertEquals("", entity.getRoles());
        assertFalse(entity.isActive());
    }

    @Test
    void settersUpdateFields()
    {
        SecurityAccountEntity entity = new SecurityAccountEntity(
                "usr-3", "test", "Test User", "oldHash", true, "ADMIN");

        entity.setDisplayName("Updated Name");
        entity.setPasswordHash("newHash");
        entity.setActive(false);
        entity.setRoles("PROFESSOR");

        assertEquals("Updated Name", entity.getDisplayName());
        assertEquals("newHash", entity.getPasswordHash());
        assertFalse(entity.isActive());
        assertEquals("PROFESSOR", entity.getRoles());
    }
}
