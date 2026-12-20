package com.dess.repport.domain;

import java.util.UUID;

public record Repport(
    String id,
    String userId,
    String content
) {
    public Repport {
        if (isEmpty(id)) {
            throw new IllegalArgumentException("L'identifiant est obligatoire.");
        }
        if (isEmpty(userId)) {
            throw new IllegalArgumentException("L'identifiant de l'utilisateur est obligatoire.");
        }
        if (isEmpty(content)) {
            throw new IllegalArgumentException("Le contenu est obligatoire.");
        }
    }
    private static boolean isEmpty(String s) {
        return s == null || s.isBlank();
    }

    public static Repport createNew(String userId, String content) {
        return new Repport(UUID.randomUUID().toString(), userId, content);
    }
}
