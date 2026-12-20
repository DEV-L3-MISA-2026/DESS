# Répartition des tâches : refonte, permissions et nouvelles fonctions

## De quoi il s'agit

Ce document répartit toutes les nouvelles tâches entre les dix
collaborateurs. Chaque personne sait ce qu'elle doit faire, sur quelles
pages, et comment on saura que le travail est terminé.

Répartition **revue le 18 décembre 2026** pour tenir compte des décisions
DEC-1 à DEC-4 : les tâches déplacées par ces décisions (arbre des groupes,
comptes par installation, rattrapage, calcul des notes, permissions des
professeurs) sont rééquilibrées ci-dessous entre leurs nouveaux
responsables.

Le document `docs/shell-permissions-tasks.md` reste en annexe technique.
Il détaillait seulement deux chantiers. Ici, tout est regroupé au même
endroit, avec les mêmes codes de tâches (SH, SEC, INST, PPL, GRP, ASM,
EXM, SCH, QUA, DEC, R) pour que les liens dans `COLLABORATORS.md`, le PMP
et `docs/security-module.md` restent valables.

## La règle d'équité

Le travail est partagé de la même façon pour tout le monde :

- **Une grosse tâche** par personne, dans son domaine habituel : une
  nouvelle fonction, ou la correction d'un problème connu.
- **Un nettoyage de ses propres pages** : cacher les champs inutiles,
  remplacer les identifiants tapés au clavier par des listes, masquer les
  boutons d'écriture aux personnes qui n'ont pas le droit d'écrire,
  rendre les pages utilisables sur téléphone. Personne ne nettoie les
  pages d'un autre module.
- **Sergio** ne reçoit pas de tâche de code. Les décisions DEC-1 à DEC-4
  sont tranchées ; il reste à sa charge le choix de l'effet du rattrapage
  sur la moyenne (ASM-1), la relecture de toutes les demandes de fusion
  (pull requests) et les fusions elles-mêmes. C'est un vrai travail,
  compté comme les autres.
- **Vahatra** reçoit l'audit du shell, les tests partagés, et en plus la
  qualité du scheduling : capacité des salles, concurrence des
  réservations et tests d'intégration des imports (QUA-3 à QUA-5). C'est
  son domaine habituel (pages de réservation, qualité). Son audit
  débloque celui des autres, donc elle le fait en premier.

Si une tâche prend plus de temps que prévu, on déplace la tâche simple
suivante, on ne change pas de responsable au milieu d'une tâche.

## Tableau récapitulatif

Chaque ligne est une personne. La colonne « Sa part du système de
permission » donne, pour chacun, sa tâche permission précise : elle est
ainsi visible ici, sans devoir chercher dans tout le document. Le détail
de chaque tâche est dans la section du même nom, plus bas.

| Personne | Sa grosse tâche | Autres tâches | Sa part du système de permission | Le nettoyage de ses pages |
|---|---|---|---|---|
| **Sergio** | — | DEC-1 à DEC-4 tranchées ; choisir l'effet du rattrapage sur la moyenne, parmi 3 options (ASM-1) | DEC-4 tranchée : `assessment:write` pour les professeurs, aucun nouveau code ; relecture des changements de sécurité | Relecture de chaque demande de fusion |
| **Ronhy** | Afficher l'institution en graphe, au lieu d'une liste (INST-2) | Corriger les types d'unités (INST-1) ; code de l'institution jamais affiché (INST-3) ; définir « dernière entité » pour l'arbre des groupes (GRP-3) | R3 sur les pages de l'institution : écrire réservé au droit `institution:write` | Pages de l'institution |
| **Iavo** | Rôles par module utilisables (SEC-1) | Comptes propres à l'installation (DEC-1a, SEC-3) ; retirer l'adresse MAC si elle existe (SEC-4) | SEC-1 (rôles par module), SEC-2 (professeurs créent les examens), SEC-5 (UI modulaire page sécurité : mode normal/custom, rôles par module, activer/désactiver) | Page de sécurité |
| **Mikajy** | Corriger le shell : sidebar, tiroir mobile, barre du haut (SH-1) | Sans sidebar pour créer l'institution (SH-3) ; retirer « Upcoming bookings » et « Quick actions » (SH-4) | Tableau de bord : ses actions sont déjà filtrées par le droit de l'utilisateur, à revérifier après le nettoyage | CSS du shell (disposition des pages) |
| **Tanjona** | Importer les étudiants par fichier CSV, XML ou XLSX (PPL-1) | Classe via le groupe feuille, avec Gilbert (GRP-3/PPL-2) ; activation à la création (PPL-3) ; création par admin de niveau (PPL-4) ; périodes sans saisie manuelle (PPL-5) | R3 : droits `people:write` et `academic:write` sur ses pages | Pages des personnes et des programmes |
| **Gilbert** | Réparer l'ajout de groupe, qui ne marche pas (GRP-1) | Arbre des groupes rattaché à la dernière entité (GRP-3, mené avec Tanjona) | R3 : droit `academic:write` sur les pages des groupes | Pages des groupes |
| **Fabien** | Moyenne générale par programme, pondérée par les crédits (ASM-1) | Notes saisies à la main ou importées par fichier ; OCR (IA) seulement plus tard, hors application (ASM-2) | R3 : droit `assessment:write` sur les évaluations et les résultats | Pages des évaluations et des résultats |
| **Christian** | Examens de rattrapage, seulement après une session normale (EXM-1) | Appui sessions pour l'import de notes (ASM-2) | EXM-2 : formulaires d'examen visibles pour les professeurs seulement, après SEC-2 ; R3 sur ses pages | Pages des sessions d'examen et des placements |
| **Miranto** | Refonte des formulaires de réservation (SCH-1) | Contrat de réservation pour les rattrapages (SCH-2) ; appui capacité/concurrence avec Vahatra (QUA-3, QUA-4) | R3 : droit `scheduling:write` sur les pages des salles et des emplois du temps | Pages des salles et des emplois du temps |
| **Vahatra** | Audit du shell en conditions réelles (SH-2) | Matrice des permissions + coordination des tests (QUA-1) ; capacité des salles de bout en bout (QUA-3) ; concurrence des réservations (QUA-4) ; tests d'intégration des imports (QUA-5) ; vérifier la page « accès refusé » | QUA-1 : tester la matrice des permissions des rôles en lecture seule | Pages des emplois du temps (QUA-2), avec Miranto |

### Système de permission : toutes les tâches, au même endroit

| Partie | Tâche | Responsable |
|---|---|---|
| Décision | DEC-4 — `assessment:write` pour les professeurs, aucun nouveau code (tranchée) | Sergio |
| Serveur | SEC-1 — rôles par module utilisables (comptes, invitations, migration) | Iavo |
| Serveur | SEC-2 — les professeurs peuvent créer des examens | Iavo |
| Pages | SEC-5 — UI modulaire page sécurité : mode normal/custom, rôles par module, activer/désactiver un compte | Iavo |
| Pages | R3 — cacher les boutons d'écriture à ceux qui n'ont pas le droit | Chaque responsable, sur ses pages |
| Pages | EXM-2 — formulaires d'examen réservés aux professeurs | Christian |
| Tests | QUA-1 — matrice des permissions + page 403 vérifiée | Vahatra |

Les codes du détail correspondent à ce tableau :
INST = Ronhy, SEC = Iavo, SH = Mikajy et Vahatra, PPL = Tanjona,
GRP = Gilbert, ASM = Fabien, EXM = Christian, SCH = Miranto, QUA = Vahatra,
DEC = décisions de Sergio, R = règles communes de nettoyage.

## Ce qui est déjà vérifié dans le code

Ces points ont été contrôlés le 17 décembre 2026. Ils évitent de partir
sur de mauvais diagnostics :

- Le tableau de bord affiche encore « Upcoming bookings » et
  « Quick actions » (`dashboard/index.jsp`). Ils doivent disparaître (SH-4).
- Deux formulaires demandent encore de taper un numéro au clavier : le
  numéro d'étudiant (`academic/groups/members.jsp`) et le numéro de
  période (`academic/groups/index.jsp`). Partout ailleurs, les listes
  déroulantes existent déjà.
- Le rôle `PROFESSOR` peut seulement lire les évaluations. Il ne peut pas
  créer d'examen aujourd'hui (SEC-2, EXM-2).
- Une personne (`Person`) n'a ni institution de rattachement, ni « classe ».
  Pour la classe, DEC-3 a tranché : la classe est le groupe d'inscription
  (PPL-2). En revanche, le groupe actuel est plat — il n'a pas de parent —
  donc l'arbre de groupes (GRP-3) est bien du nouveau modèle.
- Il n'existe aucun import d'étudiants par fichier (PPL-1 est du nouveau code).
- Aucun identifiant d'adresse MAC n'existe dans le code ni dans la
  configuration. S'il apparaît quelque part, c'est dans les données ou sur
  une page affichée. SEC-4 commence donc par chercher, puis retire.
- Les commentaires du code disent que le rattrapage et le calcul de notes
  sont « hors MVP » (`Result.java`). DEC-2 les ajoute au périmètre :
  les livraisons ASM-1 et EXM-1 mettront ces commentaires à jour.
- La page de configuration livrée avec le projet déclare une université
  (`config/institution.xml`). C'est lié au problème « l'institution est
  toujours sur université » corrigé par INST-1.

## Les quatre décisions de Sergio

Les quatre décisions sont tranchées (18 décembre 2026), y compris la
question du rattachement dans DEC-3. Elles sont notées dans la
description de chaque demande de fusion concernée.

1. **DEC-1 — Comptes par institution. Tranchée : option (a).**
   Aujourd'hui, le projet fonctionne ainsi : on installe DESS pour une
   institution, par exemple l'Université X. L'installation a sa propre
   base de données. Le premier administrateur se crée sur la page
   `/setup`, puis invite les autres comptes par email. Un compte n'a
   donc pas besoin de dire à quelle institution il appartient : il n'y en
   a qu'une par installation.
   La demande « création de comptes par institution » peut vouloir dire
   deux choses très différentes :
   - **(a) Garder le fonctionnement actuel** : chaque institution
     installée crée ses propres comptes dans sa propre installation
     (premier administrateur, puis invitations). Aucun nouveau champ,
     aucun changement de modèle.
   - **(b) Plusieurs institutions dans la même installation** : une seule
     base pour toutes, et chaque compte serait rattaché à une institution
     (choix au moment de l'invitation et de la connexion). C'est un gros
     chantier qui contredit la règle actuelle « une institution par base »
     (PMP, §7).
   **Décidé : l'option (a).** Chaque institution installée crée ses
   propres comptes dans sa propre installation. C'est cohérent avec le
   but du projet : une utilisation **locale**, une installation par
   institution (PMP, §7). L'option (b) — plusieurs institutions dans une
   même installation — est écartée : elle n'est pas construite. SEC-3
   devient donc une simple vérification du parcours existant, et non un
   chantier multi-institutions.
2. **DEC-2 — Tranchée.** Le rattrapage n'existe que si une session normale
   a déjà été créée pour la même évaluation. Il est ensuite créé comme
   n'importe quel examen (même parcours), ce qui respecte la règle actuelle
   du code (« un rattrapage est une nouvelle évaluation »).
   Les notes sont saisies manuellement ou importées depuis un fichier
   (CSV/XLSX, ASM-2). Un modèle d'IA/OCR est une possibilité ultérieure,
   hors application : il lit le document physique et retourne un fichier
   XLSX/CSV, qui est ensuite importé normalement.
   Calcul des notes (ASM-1) : moyenne générale par programme pondérée
   par les crédits, absent/excusé comptés 0, ni arrondi ni seuil pour
   le moment. Reste un seul choix : l'effet du rattrapage sur la
   moyenne, parmi les 3 options listées dans ASM-1.
3. **DEC-3 — Tranchée pour les groupes.** Une classe **est** un groupe.
   Il n'y a donc pas d'attribut « classe » séparé sur l'étudiant. On a
   choisi le mot « groupe » parce qu'une classe peut ne pas exister dans
   certains types d'institution. Les groupes forment un **arbre** :
   par exemple GROUPE A → GROUPE A1, GROUPE A2 → GROUPE A21, GROUPE A22.
   Un groupe est rattaché à la **dernière entité** de la structure de
   l'institution (l'unité la plus basse, sans enfant). L'étudiant inscrit
   dans un groupe (feuille de l'arbre) y trouve sa classe.
   Conséquences : PPL-2 ne crée plus de champ « classe » ; GRP-3 (Gilbert)
   ajoute le groupe parent et le contrôle « dernière entité » — le modèle
   actuel est plat et ne connaît ni l'un ni l'autre.
   **Personne sans rattachement : impossible.** Tous les comptes sont
   créés par l'administrateur de l'installation, et c'est lui qui envoie
   les emails d'invitation. Chaque compte est donc forcément rattaché à
   l'institution de cette installation (DEC-1 option a, usage local).
   Il n'y a aucun cas « personne sans institution » à prévoir ni à coder.
   PPL-4 est débloqué.
4. **DEC-4 — Tranchée.** Le professeur reçoit le droit existant
   `assessment:write`. **Aucun nouveau code de permission** : on garde
   uniquement des droits `read`/`write` par module, pour minimiser les
   permissions et la complexité pour le moment. L'étudiant reste en
   lecture seule. Débloque SEC-2 et EXM-2.

## Shell et pages de première configuration — Mikajy, Vahatra, Ronhy

Le shell actuel est déjà livré (commit `cf38744`, PR #258). Il ne s'agit
donc pas de le refaire, mais de le vérifier page par page et de corriger
ce qui ne colle pas aux documents de design (`docs/design/`). Aucune
nouvelle couleur ou taille ne peut être inventée sans mettre à jour ces
documents d'abord.

- **SH-2 — Vahatra : l'audit, en premier.** Vahatra ouvre l'application
  réelle, en largeur d'écran normale, tablette et téléphone, et navigue
  au clavier seulement. Il compare chaque écran au catalogue des
  composants et aux 37 points de `UX_RULES.md`. Résultat attendu : une
  liste « conforme / à corriger », avec des captures d'écran. Un point
  n'est coché que s'il a été réellement essayé.
  *Terminé quand : la liste de contrôle est passée en entier et chaque
  écart est écrit noir sur blanc.*
- **SH-1 — Mikajy : les corrections du shell.** À partir de la liste de
  Vahatra : le bouton de la sidebar (nom accessible, `aria-expanded`,
  `aria-controls`), les infobulles de la sidebar réduite, le tiroir du
  téléphone (fermé par défaut, Échap le ferme, le focus revient au
  bouton), la barre du haut et le fil d'Ariane. Fichiers habituels :
  `sidebar.jsp`, `topbar.jsp`, les CSS associés.
  *Terminé quand : la navigation marche au clavier sur les trois
  largeurs, sans défilement horizontal.*
- **SH-3 — Mikajy et Ronhy : pas de sidebar pour créer l'institution.**
  Pendant la toute première configuration, les pages s'affichent seules,
  sans le menu latéral, comme la page de création du premier compte le
  fait déjà. Mikajy fournit le mode « sans shell », Ronhy l'applique aux
  pages de création de l'institution.
  *Terminé quand : une nouvelle installation crée son institution sans
  jamais voir la sidebar.*
- **SH-4 — Mikajy : nettoyer le tableau de bord.** Retirer les panneaux
  « Upcoming bookings » et « Quick actions », leurs textes anglais et
  français, et vérifier la mise en page du tableau de bord sans eux.
  Vahatra revérifie.
  *Terminé quand : ces deux panneaux et leurs textes ont disparu, et le
  tableau de bord reste lisible.*

## Institution — Ronhy

- **INST-1 — Corriger la page des types d'unités.** Reproduire le
  problème « l'institution reste toujours sur université », puis corriger
  : le type de l'institution (école, université, …) doit pouvoir être
  choisi dans la configuration et dans l'éditeur, avec des tests de
  validation.
  *Terminé quand : on peut créer une institution qui n'est pas une
  université, et un type invalide est refusé avec un message clair.*
- **INST-2 — L'institution en graphe.** Remplacer la présentation en
  liste par un graphe de la hiérarchie (qui dépend de qui), construit
  avec les données existantes. Sur petit écran, une liste lisible reste
  disponible : l'information ne doit jamais passer par la couleur seule.
  C'est la grosse tâche de Ronhy.
  *Terminé quand : la hiérarchie se lit d'un coup d'œil en graphe, et la
  version liste donne la même information.*
- **INST-3 — Le code de l'institution ne s'affiche jamais.** Le code est
  généré par le serveur, en arrière-plan. Il disparaît des formulaires et
  des pages. L'utilisateur n'a ni à le taper ni à le voir.
  *Terminé quand : aucun écran ne montre le code de l'institution.*
- **INST-4 — Nettoyage des pages de l'institution.** Appliquer les
  règles R1 à R5 (voir plus bas) : champs techniques cachés, choix des
  unités par liste avec recherche, actions d'écriture réservées au droit
  `institution:write`.

## Système de permission — côté serveur : Iavo ; côté pages : chaque responsable

Le système actuel reste en place : trois rôles (`ADMIN`, `PROFESSOR`,
`STUDENT`), des droits de lecture/écriture par module, et un contrôle sur
le serveur pour chaque route (`SecurityFilter`). On l'étend, on ne le
remplace pas. Cacher un bouton n'est jamais la sécurité : c'est seulement
plus agréable, le serveur continue de refuser (erreur 403).

Le tableau « Système de permission : toutes les tâches, au même endroit »,
en tête de document, regroupe toutes ces tâches. En résumé : côté serveur
SEC-1, SEC-2 et SEC-5 pour Iavo ; côté pages R3 pour chaque responsable et
EXM-2 pour Christian ; DEC-4 pour Sergio ; QUA-1 pour Vahatra.

SEC-3 (comptes par institution) et SEC-4 (identifiant MAC) sont décrites
dans cette section, mais ce ne sont pas des tâches de permission à
proprement parler.

- **SEC-1 — Rendre les rôles par module utilisables.** Le code peut déjà
  fabriquer un rôle limité à un module (`RoleCatalog.forModule`), mais
  personne ne l'utilise : la lecture des rôles (`byCode`) et la règle de
  base de données des invitations ne connaissent que les trois rôles
  principaux. Iavo branche ces rôles par module partout : lecture,
  comptes, invitations, avec une nouvelle migration Flyway livrée avec
  la fonction. DEC-4 s'applique aussi ici : on reste sur `read`/`write`
  par module, **aucun nouveau code fin** (pas de `exam:create` ou
  équivalent) — minimiser les permissions pour le moment.
  *Terminé quand : un rôle comme `ACADEMIC_EDITOR` peut être lu, stocké,
  donné à un compte et transmis par invitation ; tests de réussite et
  d'échec dans `RolePermissionMatrixTest` et les tests d'invitation.*
- **SEC-2 — Les professeurs créent les examens.** DEC-4 est tranchée :
  le professeur reçoit le droit existant `assessment:write` (aucun nouveau
  code de permission). L'étudiant reste en lecture seule, la matrice de
  contrôle du filtre et ses tests sont mis à jour. Christian fait la
  partie affichage (EXM-2).
  *Terminé quand : un professeur connecté peut créer un examen, un
  étudiant reçoit un refus clair.*
- **SEC-3 — Comptes de l'installation (DEC-1 tranchée, option a).**
  Chaque institution installée crée ses propres comptes dans sa propre
  installation : c'est le fonctionnement actuel, cohérent avec une
  utilisation locale (une installation = une institution, PMP §7).
  SEC-3 est donc simple : vérifier et corriger ce parcours existant
  (premier administrateur via `/setup`, puis invitations par email),
  sans aucun rattachement multi-institutions. Cette vérification est
  livrée dans la **même demande de fusion que SEC-5** (une seule
  livraison « comptes de l'installation » pour Iavo, pas deux).
  *Terminé quand : sur une installation neuve, le premier administrateur
  se crée puis invite les comptes de son institution, et l'installation
  ne contient que les comptes de cette institution.*
- **SEC-4 — Retirer l'identifiant d'adresse MAC.** Il n'existe pas dans
  le code (vérifié le 17 décembre 2026). Iavo cherche dans l'application
  en marche et dans les données (lignes importées ou d'exemple, pages qui
  affichent un identifiant technique) et retire tout ce qu'il trouve.
  Si rien n'est trouvé, il le note dans la demande de fusion.
- **SEC-5 — Page de sécurité et UI modulaire des permissions.**
  L'interface modulaire a été **livrée par la PR #267** (fusionnée le
  19 décembre 2026, avec SEC-1 et SEC-2) : sélecteur `permissionMode`
  **normal / custom** dans les formulaires de la page sécurité
  (création de compte, invitation, rôles d'un compte), fragment
  `security/role-permissions.jspf` avec les cases par module
  lecteur/éditeur, `assets/js/security.js`, actions activer/désactiver,
  changer les rôles et supprimer un compte (`AccountServlet`), textes
  en français et en anglais.
  Reste à vérifier dans l'application réelle (Iavo, avec Vahatra/QUA-1) :
  le mode custom attribue bien les codes de rôle par module (compte et
  invitation), le mode normal garde les trois rôles habituels, les cases
  sont utilisables au clavier avec des libellés visibles, et un
  non-administrateur reçoit toujours 403.
  *Terminé quand : cette vérification est faite et consignée ; les
  écarts éventuels deviennent de petites corrections dans SEC-5.*

## Personnes et formation — Tanjona et Gilbert

- **PPL-1 — Importer les étudiants par fichier (CSV, XML, XLSX).**
  C'est la grosse tâche de Tanjona. Une page d'envoi de fichier : le
  fichier est lu, chaque ligne est contrôlée par le service des personnes
  existant, et le résultat affiche ligne par ligne ce qui a été accepté
  et ce qui a été refusé (avec la raison). Pas d'import silencieux à
  moitié. Premier livrable : le CSV. XLSX et XML ensuite.
  *Terminé quand : un fichier valide crée ses étudiants, un fichier avec
  une ligne fausse explique l'erreur sans créer de doublon silencieux.*
- **PPL-2 — La classe de l'étudiant, c'est son groupe (DEC-3 tranchée).**
  Il n'y a **pas** de nouvel attribut « classe » sur l'étudiant : sa classe
  est le groupe où il est inscrit (le groupe feuille de l'arbre, GRP-3).
  PPL-2 n'est donc plus une tâche séparée : elle est **fusionnée dans
  GRP-3** — Tanjona y apporte la partie inscription/affichage (afficher
  le groupe feuille comme « classe » sur les pages des personnes, à
  partir de l'inscription existante ; aucun champ à créer), Gilbert mène
  le modèle et l'arbre. On ne compte plus PPL-2 deux fois.
- **PPL-3 — Activer dès la création.** Toute personne créée par les pages
  est créée active. Une personne inactive peut être réactivée depuis la
  page des personnes.
- **PPL-4 — Chaque niveau crée ses personnes.** Un administrateur ne
  crée des personnes que dans son bout de l'arborescence (son unité et
  ses descendants), **dans l'unique institution de l'installation**
  (DEC-1 option a : usage local, pas de comptes multi-institutions).
  Tanjona s'occupe des personnes, Iavo des comptes
  (SEC-3), Ronhy de la portée par niveau. DEC-1 et DEC-3 sont tranchées :
  personne sans rattachement impossible — chaque compte vient de
  l'administrateur de l'installation, qui invite par email.
  *Terminé quand : un administrateur de faculté crée une personne dans
  sa faculté, et se voit refuser une création hors de sa zone.*
- **PPL-5 — Périodes des programmes sans saisie manuelle.** Dans les
  formulaires de programme, on choisit une période existante dans une
  liste avec recherche, au lieu de taper ou d'ajouter des périodes à la
  main.
- **PPL-6 — Nettoyage des pages de Tanjona.** Règles R1 à R5 sur la page
  des personnes et les parties programmes/périodes de la partie
  académique : boutons d'écriture réservés aux droits `people:write` et
  `academic:write`, champs techniques cachés, listes déroulantes.
- **GRP-1 — Réparer l'ajout de groupe.** Problème signalé : l'ajout de
  groupe ne marche pas encore. Gilbert reproduit le parcours complet
  (formulaire des groupes → `StudentGroupsServlet.createGroup`), trouve
  la cause, corrige, et ajoute un test de régression (cas qui marche,
  cas qui doit échouer). Vahatra aide sur le test (QUA-1). La correction
  suit DEC-3 : le rattachement d'un groupe vise la dernière entité de
  l'institution (GRP-3) ; GRP-1 ne doit pas introduire de rattachement
  contraire avant que GRP-3 arrive.
  *Terminé quand : créer un groupe depuis la page fonctionne, avec un
  test qui prouve qu'il fonctionnera encore demain.*
- **GRP-2 — Nettoyage des pages des groupes.** Remplacer les deux
  numéros tapés au clavier (étudiant et période, voir les vérifications
  ci-dessus) par une recherche dans une liste. Protéger les actions
  d'écriture, cacher les champs techniques, vérifier l'affichage sur
  téléphone.
- **GRP-3 — L'arbre des groupes, rattaché à la dernière entité.**
  Décision DEC-3 : un groupe peut avoir un groupe parent
  (A → A1, A2 → A21/A22), et un groupe est rattaché à la **dernière
  entité** de la structure de l'institution (unité sans enfant).
  Aujourd'hui le modèle (`StudentGroup`) est plat : il a une unité
  propriétaire et une période, mais aucun parent. Gilbert ajoute le
  parent (champ + migration), la création/l'affichage de l'arbre, et le
  contrôle suivant : l'unité propriétaire doit être une dernière entité,
  vérifiée via l'interface du module institution (Ronhy). Un groupe
  parent doit exister dans la même période et ne peut pas être le groupe
  lui-même. L'inscription d'un étudiant se fait dans un groupe feuille :
  c'est sa classe. **Répartition dans GRP-3** : Gilbert mène le modèle,
  la migration et les pages des groupes ; **Tanjona co-porte la partie
  inscription** — inscrire l'étudiant dans le groupe feuille et afficher
  ce groupe comme sa classe (PPL-2 fusionnée ici) ; Ronhy définit le
  contrôle « dernière entité » côté institution. Ainsi GRP-3 n'est pas
  une charge supplémentaire entière pour Gilbert seul.
  *Terminé quand : on peut créer A2 puis A21 sous A2, rattachés à la
  dernière entité ; rattacher à une unité qui a des enfants est refusé
  avec un message clair ; tests de réussite et d'échec.*

## Évaluations et examens — Fabien et Christian

- **ASM-1 — Calculer les notes.** Il n'y a pas de problème technique :
  le code sait déjà enregistrer une note par étudiant et par évaluation
  (`SCORED`, ou `ABSENT`/`EXCUSED` sans note), avec un maximum propre à
  chaque évaluation. Ce qui manque, ce sont les **règles métier** du
  calcul — elles ont été volontairement exclues du MVP (moyennes,
  pondérations et classements sont « hors MVP » dans `ResultStatus.java`).
  Règles tranchées pour le calcul (18 décembre 2026) :
  1. **Quoi calculer** : la **moyenne générale par programme**, pour un
     étudiant, **quand toutes les notes ont été entrées**. Tant qu'une
     note d'une évaluation du programme manque encore pour cet étudiant,
     il n'y a pas de moyenne affichée : le résultat est « incomplet »
     (ce n'est pas un zéro).
  2. **Pondération par les crédits** : chaque évaluation compte selon
     les crédits de son cours/module dans le programme.
     Formule : `Σ(note × crédits) / Σcrédits`, sur les évaluations du
     programme de l'étudiant.
  3. **`ABSENT`/`EXCUSED` comptés comme 0** : la note vaut zéro, mais les
     crédits de l'évaluation restent au dénominateur.
  4. **Rattrapage : trois options possibles, choix restant à trancher
     par Sergio avant le code** — (i) il remplace la note normale,
     (ii) on garde la meilleure des deux notes, (iii) les deux comptent
     (moyenne des deux). Une seule règle sera appliquée partout (ASM-1),
     une fois choisie.
  5. **Arrondi et seuil : pas encore dans l'horizon du projet.** Aucun
     arrondi métier ni seuil de réussite à décider pour le moment ; la
     moyenne calculée s'affiche sans mention de réussite ou d'échec.
  Ensuite, Fabien livre un service de calcul testé avec des valeurs
  connues à l'avance, affiché sur les pages de résultats. Cette
  livraison met aussi à jour les commentaires « hors MVP » du code des
  résultats, remplacés par les règles DEC-2.
  *Terminé quand : pour des notes d'exemple (dont un absent compté 0),
  la moyenne générale affichée est la moyenne pondérée attendue, et
  les tests le prouvent.*
- **ASM-2 — Entrer les notes : à la main ou par fichier.** Le professeur
  envoie sa feuille par email, hors de l'application. Dans l'application,
  Fabien livre deux entrées, avec le même contrôle par ligne (note dans
  la bonne plage, absent/excusé possibles, erreurs expliquées ligne par
  ligne, rien n'est enregistré tant que le serveur n'a pas confirmé) :
  1. la saisie manuelle en une fois, dans la page de saisie existante ;
  2. l'import d'un fichier CSV ou XLSX reprenant la feuille du professeur.
  **Appui de Christian** : pour le point 2, Christian relit la partie
  « session/candidats » du fichier importé, côté sessions d'examen
  (EXM-1) ; Fabien reste responsable de l'entrée des notes.
  Aucune fonction d'envoi d'email n'est ajoutée.
  **Plus tard seulement (hors premier livrable)** : un modèle d'IA/OCR lit
  le document physique (photo/scan) et retourne un fichier XLSX/CSV ;
  l'application importe ensuite ce fichier comme au point 2, sans OCR
  intégré. L'OCR ne bloque donc pas ASM-2.
- **ASM-3 — Nettoyage des pages de Fabien.** Règles R1 à R5 sur les pages
  d'évaluations et de résultats.
- **EXM-1 — Examens de rattrapage.** DEC-2 est tranchée : un rattrapage
  n'existe que si une session **normale** a déjà été créée pour la même
  évaluation. Il est ensuite créé comme n'importe quel examen — mêmes
  formulaires, même parcours, même service de réservation — ce qui
  respecte la règle actuelle du code (« un rattrapage est une nouvelle
  évaluation »). Sans session normale préalable, la création d'un
  rattrapage est refusée avec un message clair. Miranto s'occupe de la
  partie réservation (SCH-2).
- **EXM-2 — Création d'examen par les professeurs, côté affichage.**
  Après SEC-2 : les formulaires de création/modification d'examen
  s'affichent pour le professeur, pas pour l'étudiant. Nettoyage R1 à R5
  des pages de sessions d'examen et de placement des candidats.

## Emplois du temps et qualité — Miranto et Vahatra

- **SCH-1 — Refonte des formulaires de réservation.** C'est la grosse
  tâche de Miranto : salle, professeur et groupe se choisissent dans une
  liste avec recherche, jamais en tapant un identifiant. Champs
  techniques cachés, actions d'écriture réservées au droit
  `scheduling:write`, pages lisibles sur téléphone avec la liste
  chronologique en alternative au tableau.
- **SCH-2 — Réservation des rattrapages.** Le contrat du service de
  réservation ne change pas. Miranto garantit qu'une session de
  rattrapage — créée seulement après une session normale (DEC-2, EXM-1)
  — se réserve exactement comme une session normale (avec Christian).
  Le test de concurrence correspondant est écrit par Vahatra (QUA-4).
- **QUA-1 — Les tests partagés.** Chaque responsable écrit les tests de
  **sa** tâche (succès + échec, définition de done) : Gilbert ceux de
  GRP-1/GRP-3, Tanjona ceux de PPL-1, Fabien ceux de ASM-1/ASM-2,
  Christian ceux de EXM-1, Iavo ceux de SEC-2/SEC-3. Vahatra ne fabrique
  pas tous ces tests à leur place ; il écrit lui-même **ce qui est
  partagé** et coordonne le reste :
  - la matrice des permissions pour les rôles en lecture seule (SEC-1) ;
  - la cohérence DEC-1→DEC-4 entre les tâches : installation neuve et
    premier administrateur (SEC-3), professeur peut créer un examen vs
    étudiant refusé (SEC-2), rattrapage refusé sans session normale
    (EXM-1), arbre accepté et rattachement à une non-dernière entité
    refusé (GRP-3) ;
  - la relecture des tests de régression/import des autres (GRP-1,
    PPL-1, ASM-2) pour qu'ils couvrent bien les cas d'erreur.
  Il vérifie aussi la page « accès refusé » dans le navigateur et la
  réponse JSON 403 pour l'API, dans l'application réelle.
- **QUA-2 — Pages d'emploi du temps.** Vahatra poursuit son travail
  habituel sur les pages de réservation, avec Miranto : textes clairs,
  présentation agréable, en complément de SCH-1. Elle vérifie aussi
  l'alternative en liste chronologique sur petit écran.
- **QUA-3 — Capacité des salles, de bout en bout.** Le service de
  réservation sait déjà refuser une salle trop petite
  (`BookingServiceImpl.checkCapacity` : la capacité requise doit être
  déclarée et ne pas dépasser la capacité de la salle), et la page des
  salles affiche déjà cette capacité. Vahatra vérifie le parcours
  complet — page de réservation → servlet → service — pour chaque flux
  qui réserve une salle (session d'enseignement, examen, rattrapage) :
  la taille du groupe doit bien arriver comme capacité requise.
  S'il manque un maillon, elle le corrige avec Miranto (propriétaire du
  service de réservation). Le refus doit être un message clair pour
  l'utilisateur (« salle trop petite pour ce groupe »), jamais une
  erreur technique brute.
  *Terminé quand : un groupe qui tient dans la salle est accepté, un
  groupe trop grand est refusé avec un message clair ; tests des deux
  cas dans l'application réelle.*
- **QUA-4 — Concurrence des réservations.** Vahatra étend les tests de
  concurrence existants (`ExamSessionConcurrencyTest`,
  `BookingPersistenceTest`, sur PostgreSQL réel) au cas du rattrapage :
  deux demandes simultanées pour la même salle — une session normale et
  un rattrapage qui se chevauchent — ne peuvent pas aboutir toutes les
  deux.
  *Terminé quand : le test prouve qu'une seule des deux demandes est
  acceptée, l'autre est refusée proprement, et qu'il n'y a aucune
  double réservation en base.*
- **QUA-5 — Tests d'intégration des imports.** Vahatra écrit les tests
  de bout en bout des deux imports, en complément des tests unitaires
  de leurs responsables : l'import d'étudiants (PPL-1, Tanjona) et
  l'import de notes par fichier (ASM-2, Fabien). Pour chacun : un
  fichier valide est accepté avec le bon nombre de lignes créées, les
  lignes invalides sont rejetées **une par une avec la raison**, sans
  doublon silencieux et sans import partiel caché. Elle rejoue aussi
  les deux imports dans l'application en marche, avec des fichiers
  d'essai (fixtures de test uniquement, rien dans les données livrées).
  *Terminé quand : les deux imports sont prouvés valides et invalides
  de bout en bout, rapport d'erreurs ligne par ligne à l'appui.*

## Les règles communes de nettoyage (R1 à R5)

Chacun applique ces règles **sur les pages de son module**. Sergio les
vérifie en relecture.

1. **R1 — Cacher tout ce qui peut l'être.** Aucun champ technique ne
   s'affiche : identifiant interne, code, créateur, dates techniques,
   identifiant type MAC. Ce que le serveur génère reste côté serveur.
   *Exemple : le code de l'institution (INST-3).*
2. **R2 — Ne jamais taper un identifiant.** On choisit dans une liste,
   avec une recherche par nom. *Exemples à corriger en premier : le
   numéro d'étudiant et le numéro de période des pages des groupes
   (GRP-2).*
3. **R3 — Cacher les boutons d'écriture à ceux qui n'ont pas le droit.**
   On utilise le test existant `sessionUser.isPermitted('module:write')`
   (déjà utilisé par la sidebar et le tableau de bord). Le serveur
   continue de protéger : un envoi direct reçoit toujours un refus 403.
   Cacher, c'est la politesse ; le filtre, c'est la sécurité.
4. **R4 — Les pages doivent être responsives.** Ordinateur, tablette,
   téléphone : les tableaux défilent dans leur zone, la page entière ne
   défile jamais horizontalement, les zones cliquables font environ
   44 px quand c'est possible.
5. **R5 — Rien de technique sur le web.** Pas d'identifiant, pas de code,
   pas de mot d'implémentation dans les textes affichés. Un statut ne se
   communique jamais par la couleur seule. Les textes sont ajoutés en
   français **et** en anglais, dans les deux fichiers de messages.

Qui nettoie quelles pages :

| Pages | Responsable du nettoyage |
|---|---|
| Institution | Ronhy |
| Personnes, programmes, périodes | Tanjona |
| Groupes, offres, membres | Gilbert |
| Salles, emplois du temps | Miranto (Vahatra en appui) |
| Évaluations, résultats | Fabien |
| Sessions d'examen, placements | Christian |
| Sécurité, connexion | Iavo |
| Shell, tableau de bord | Mikajy (audit Vahatra) |

## Dans quel ordre

1. **Tout de suite, en parallèle :** l'audit SH-2 (Vahatra), la
   reproduction GRP-1 (Gilbert), et les nettoyages R1 à R5 dans chaque
   module.
2. **Ensuite :** les correctifs du shell SH-1 et SH-4, les rôles par
   module SEC-1, l'import CSV PPL-1, l'arbre des groupes GRP-3, et côté
   Vahatra la capacité des salles (QUA-3) puis les tests d'imports
   (QUA-5) à mesure que PPL-1 et ASM-2 livrent leurs fichiers.
3. **Décisions tranchées, donc débloqués :** la création d'examen par
   les professeurs (SEC-2, EXM-2, DEC-4) ; le rattrapage (EXM-1, DEC-2)
   et le calcul de notes (ASM-1, après le choix de l'effet du rattrapage)
   ; les comptes de l'installation
   (SEC-3, DEC-1 option a) ; la création de personnes par niveau (PPL-4),
   DEC-3 étant tranchée : aucun compte sans rattachement, puisque
   l'administrateur de l'installation crée les comptes et envoie les emails.
4. **Pour finir :** l'import XLSX/XML, la page de sécurité complète
   (SEC-5, après SEC-1).

## Correspondance : chaque demande, sa tâche et son responsable

| La demande, en résumé | Tâche | Responsable |
|---|---|---|
| Pas de sidebar pendant la création de l'institution | SH-3 | Mikajy + Ronhy |
| Institution en graphe plutôt qu'en liste, plus convivial | INST-2 | Ronhy |
| Travail UI/UX « à part », dédié | Audit SH-2 + nettoyages R1–R5 | Vahatra + chaque responsable de module |
| Cacher tout ce qui peut l'être dans les champs (tous) | R1 | Tout le monde, sur ses pages |
| Ne pas afficher le créateur | R1 (voir « À confirmer ») | Tout le monde, sur ses pages |
| Pas de « Upcoming bookings » ni de « Quick actions » | SH-4 | Mikajy |
| L'ajout de groupe ne marche pas (partie académique et global) | GRP-1 | Gilbert |
| Ne plus ajouter les périodes des programmes à la main | PPL-5 | Tanjona |
| Jamais de choses techniques sur le web | R5 | Tout le monde |
| Pas d'entrée pour taper l'id ; listes et recherche | R2 | Tout le monde |
| Pages responsives | R4 | Tout le monde |
| Le code de l'université est généré en arrière-plan, jamais affiché | INST-3 | Ronhy |
| Capacité des salles respectée à la réservation (groupe trop grand refusé, message clair) | QUA-3 | Vahatra (+ Miranto) |
| Deux réservations simultanées pour la même salle : une seule passe | QUA-4 | Vahatra (+ Miranto) |
| Imports prouvés de bout en bout (étudiants et notes, erreurs ligne par ligne) | QUA-5 | Vahatra |
| Page des types d'unités à corriger : toujours « université » | INST-1 | Ronhy |
| Création de comptes par institution | SEC-3 | Iavo (DEC-1 tranchée : une institution par installation, usage local) |
| Ajouter des étudiants par CSV, XML ou XLSX | PPL-1 | Tanjona |
| Personne sans rattachement à une institution : impossible (comptes créés par l'admin de l'installation, invitations par email) | DEC-1a + DEC-3, puis PPL-4 | Sergio (tranché), puis Tanjona |
| La classe de l'étudiant = son groupe (pas d'attribut séparé) ; groupes en arbre | DEC-3, PPL-2, GRP-3 | Tanjona, Gilbert |
| Activer les personnes inactives dès la création | PPL-3 | Tanjona |
| Chaque admin de niveau crée ses personnes | PPL-4 | Tanjona (+ Iavo, Ronhy) |
| Retirer l'identifiant d'adresse MAC | SEC-4 | Iavo |
| Le professeur envoie la feuille par email : saisie manuelle ou import de fichier ; OCR/IA plus tard, hors application | ASM-2 | Fabien (Christian en appui sessions) |
| Rattrapage, seulement après une session normale créée | EXM-1 | Christian (DEC-2 tranchée) |
| Calcul des notes : moyenne générale par programme, pondérée par les crédits, absent/excusé = 0, ni arrondi ni seuil pour le moment | ASM-1 | Fabien (reste le choix de l'effet du rattrapage, Sergio) |
| Seuls les professeurs créent les examens | DEC-4, SEC-2, EXM-2 | Sergio, Iavo, Christian |
| Refonte du shell (audit, sidebar, barre, composants) | SH-2, SH-1, SH-4 | Vahatra, Mikajy |
| Permissions côté serveur (rôles par module) | SEC-1, SEC-2 | Iavo |
| Permissions côté pages (cacher l'écriture, page sécurité, page 403) | R3, SEC-5, QUA-1 | Chaque responsable de module, Iavo, Vahatra |

## Points à confirmer

Cinq demandes sont courtes ou ambiguës. Voici l'interprétation retenue
dans ce document. Si l'une est fausse, dites-le et la tâche change — rien
n'a été inventé en silence.

1. **« UI/UX bossina manokana »** — lu comme : un passage UI/UX dédié,
   séparé du travail serveur, fait par chaque responsable sur ses pages
   (nettoyages R1–R5) plus l'audit SH-2. Si cela désignait une personne
   dédiée, il faut la nommer.
2. **« Oubli du créat »** — lu comme : le champ « créateur » ne doit pas
   être affiché ni rempli à la main ; il est généré par le serveur (R1).
   Si cela voulait dire autre chose (par exemple un bouton de création
   oublié quelque part), précisez où.
3. **La feuille du professeur envoyée par email** — tranché par DEC-2 :
   l'email reste hors de l'application ; les notes sont tapées à la main
   ou importées par fichier (ASM-2), et un OCR (IA) éventuel produirait
   le fichier hors application, plus tard. Reste à confirmer : qui tape
   exactement ?
4. **La « classe » de l'étudiant** — tranché par DEC-3 : la classe est le
   groupe (feuille de l'arbre). Reste à implémenter dans GRP-3 :
   le rattachement du groupe à la dernière entité de l'institution.
5. **L'ordre des formats pour l'import (PPL-1)** — proposition : CSV
   d'abord, puis XLSX, puis XML.
   (DEC-1 est tranchée : option a, une institution par installation.)

## Règles communes de travail

- Une branche `feature/<domaine>-<sujet>` par tâche, créée depuis le
  dernier `dev`. Demande de fusion vers `dev`. Seul Sergio fusionne.
- Les changements de sécurité sont relus par Iavo ; les changements de
  shell et de design sont relus par Sergio.
- Chaque nouvelle fonction a au moins un test de réussite et un test
  d'échec. Lancez `mvn -B -ntp test` avant de demander la fusion.
- Un changement d'interface se vérifie dans l'application en marche :
  clavier, focus visible, contrastes, téléphone, et les états vide,
  erreur et succès. On ne dit pas « vérifié » sans avoir regardé —
  captures d'écran ou notes à l'appui, comme pour SH-2.
- Définition complète de « terminé » : `AGENTS.md` et `COLLABORATORS.md`.
