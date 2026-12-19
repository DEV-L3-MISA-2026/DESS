package com.dess.security.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * @brief Entité JPA qui représente une ligne de la table security_account.
 *
 * <p>Une entité JPA est une classe Java "miroir" d'une table SQL.
 * Chaque instance = une ligne dans la table.
 * JPA se charge de lire/écrire en base automatiquement.</p>
 *
 * <p>Cette classe ne contient pas de logique métier — elle est uniquement
 * un "sac de données" pour le transport entre Java et PostgreSQL.</p>
 */
@Entity
@Table(name = "security_account")
public class SecurityAccountEntity
{
    // @Id indique que c'est la clé primaire de la table
    @Id
    @Column(length = 36)
    private String id;

    // @Column mappe le champ Java sur la colonne SQL
    @Column(nullable = false, length = 100)
    private String username;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(name = "password_hash", nullable = false, length = 512)
    private String passwordHash;

    @Column(nullable = false)
    private boolean active = true;

    // Les rôles sont stockés comme une chaîne "ADMIN,PROFESSOR"
    // et convertis en Set<Role> lors de la lecture.
    @Column(nullable = false, length = 500)
    private String roles = "";

    // PPL-4: unit the account is limited to; null for the whole institution.
    @Column(name = "scope_unit_id", length = 100)
    private String scopeUnitId;

    // JPA a besoin d'un constructeur sans argument pour créer les instances
    protected SecurityAccountEntity()
    {
    }

    /**
     * Crée une entité avec toutes les valeurs nécessaires.
     *
     * @param id          identifiant unique
     * @param username    login de connexion
     * @param displayName nom affiché
     * @param passwordHash hash du mot de passe
     * @param active      compte actif ?
     * @param roles       rôles séparés par virgule
     */
    public SecurityAccountEntity(String id, String username, String displayName,
                                 String passwordHash, boolean active, String roles)
    {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.active = active;
        this.roles = roles == null ? "" : roles;
    }

    public SecurityAccountEntity(String id, String username, String displayName,
                                 String passwordHash, boolean active, String roles,
                                 String scopeUnitId)
    {
        this(id, username, displayName, passwordHash, active, roles);
        this.scopeUnitId = scopeUnitId;
    }

    // --- Getters (lecture des valeurs) ---

    public String getId()           { return id; }
    public String getUsername()     { return username; }
    public String getDisplayName()  { return displayName; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isActive()       { return active; }
    public String getRoles()        { return roles; }
    public String getScopeUnitId()  { return scopeUnitId; }

    // --- Setters (modification des valeurs) ---

    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public void setActive(boolean active)            { this.active = active; }
    public void setRoles(String roles)               { this.roles = roles == null ? "" : roles; }
    public void setDisplayName(String displayName)   { this.displayName = displayName; }
    public void setScopeUnitId(String scopeUnitId)   { this.scopeUnitId = scopeUnitId; }
}
