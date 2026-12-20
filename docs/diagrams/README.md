# Diagrammes UML — DESS

Sources D2 éditables, rendus SVG (zoomable) et PNG dans ce dossier.

| Diagramme | Source D2 | Rendu |
| --- | --- | --- |
| Cas d'utilisation | `diagramme-cas-utilisation.d2` | `diagramme-cas-utilisation.svg` / `.png` |
| Classes | `diagramme-classes.d2` | `diagramme-classes.svg` / `.png` |
| Séquences | `diagramme-sequences.d2` | `diagramme-sequences.svg` / `.png` |

Régénérer (D2 0.11+) :

```bash
d2 docs/diagrams/diagramme-classes.d2 docs/diagrams/diagramme-classes.svg
d2 docs/diagrams/diagramme-classes.d2 docs/diagrams/diagramme-classes.png
```

## Cas d'utilisation

Acteurs repris des rôles du code (`security.domain.RoleCatalog`) :
Administrateur (`ADMIN`, toutes permissions), Gestionnaire par module
(rôles `<MODULE>_READER` / `<MODULE>_EDITOR`, accès conditionné par la
permission `module:read` ou `module:write`), Enseignant (`PROFESSOR`),
Étudiant (`STUDENT`).

Chaque cas correspond à un groupe de servlets et de pages JSP
(`platform.web.*Servlet`, vues sous `WEB-INF/views/`). Relations
`<<include>>` : créer une session d'examen inclut la vérification
d'éligibilité et la réservation de salle ; inscrire un étudiant inclut
la gestion des personnes. `<<extend>>` : la saisie de notes peut
déclencher la publication des résultats.

## Classes

Classes = records Java de `com.dess.<module>.domain`, champs principaux
uniquement. Modules : `institution`, `people`, `academic`,
`scheduling`, `assessment`, `security` (`shared` ne contient que des
types techniques transverses).

Cardinalités lues source → cible, par le champ clé :

- `StudentGroup.owningUnitId` → `OrganizationalUnit` ; `CourseOffering.groupIds` → `StudentGroup` (`*..*`).
- Inscriptions : `ProgramEnrollment.studentId/programVersionId`, `GroupEnrollment.studentId/groupId`.
- Planification : `TeachingSession.roomId` et `BookingSlot.resourceId` (salle) → `Room` ; `Booking` 1 → `*` `BookingSlot`.
- Évaluations : `ExamSession.assessmentId/roomId`, candidats et surveillants par identifiants dans `people.Person` ; `Result.assessmentId/examSessionId/studentPersonId`.
- Sécurité : `UserAccount` `*..*` `Role` ; `Role` 1 → `*` `Permission` (`module:read`, `module:write`, `security:manage`, `ALL`). `AccountInvitation` crée un compte à l'acceptation.

Les interfaces de service (`*Service`) et leurs implémentations JPA ne
figurent pas dans ce diagramme : elles sont visibles dans le diagramme
de séquences. Aucun module ne lit les tables d'un autre module
(voir `docs/institution-dependency-graph.md`).

## Séquences

Scénario : création d'une session d'examen par un enseignant ou un
administrateur.

1. La page JSP envoie le formulaire avec `csrfToken`.
2. `CsrfFilter` puis `SecurityFilter` vérifient session et permission
   `assessment:write` via `AuthorizationService`.
3. `ExamSessionServiceImpl` vérifie les candidats éligibles
   (`EligibilityServiceImpl`), puis demande la réservation à
   `BookingServiceImpl` : chevauchements salle/surveillants et
   capacité de la salle.
4. Session, réservation et créneaux sont persistés dans une seule
   transaction JPA vers PostgreSQL, puis la servlet redirige vers la
   vue JSP avec un message de confirmation.

Cas d'erreur (groupe bas) : conflit de salle ou de surveillant, ou
salle trop petite. La transaction est annulée, aucun enregistrement
n'est créé, et le conflit est expliqué en texte dans la page — jamais
seulement par un badge rouge.
