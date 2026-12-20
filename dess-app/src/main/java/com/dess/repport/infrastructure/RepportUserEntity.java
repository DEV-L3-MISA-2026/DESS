package com.dess.repport.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "repport")
public class RepportUserEntity {

    @Id
    @Column(name = "id")
    private String id; // guid
    
    @Column(name = "user_id")
    private String userId; // Id de l'utilisateur qui a fait le repport

    @Column(name = "content")
    private String Content; // Contenu du signalement

    // Le constructeur vide
    public RepportUserEntity() {}

    // Getters et Setters publics
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getContent() { return Content; }
    public void setContent(String Content) { this.Content = Content; }
}
