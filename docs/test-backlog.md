# Backlog produit — tests de l'application DESS

## Comment utiliser ce backlog

Chaque item est une tâche de test précise, avec un responsable (le
propriétaire du module concerné) et un critère de réussite. Priorités :

- **P0** — bloque le chemin principal ou risque de casser des données
  (crash 500, sauvegarde partielle, calcul faux, faille d'accès).
- **P1** — important, ne bloque pas l'usage quotidien.
- **P2** — confort, robustesse, cas rares.

Coordination qualité : **Vahatra** (QUA-1 à QUA-5). Chaque responsable
écrit et exécute les tests de son module ; Vahatra relit la couverture
et tient ce backlog à jour. Un item est « fait » quand le test tourne,
passe, et que le résultat est consigné dans la demande de fusion.

Critères valables pour tous les items de saisie invalide :

- l'application ne renvoie **jamais une erreur 500** sur une donnée
  saisie par l'utilisateur ;
- le message affiché est **clair, en français et en anglais**, sans
  terme technique (pas d'identifiant, pas de message d'exception brut) ;
- **rien n'est sauvegardé partiellement** : la transaction entière est
  refusée ou acceptée ;
- les valeurs déjà tapées sont **conservées** dans le formulaire après
  l'erreur, pour corriger sans tout retaper.

## Épic 1 — Données illogiques dans les formulaires (tests négatifs)

Entrer exprès des données absurdes, limites ou malveillantes dans chaque
formulaire, et vérifier le comportement ci-dessus.

### Transverse (tous les formulaires)

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-01 | Champs requis vides ou seulement des espaces, sur chaque formulaire de création | P0 | Chaque responsable de module |
| TB-02 | Texte très long (10 000 caractères) dans les noms, codes et titres — régression du crash HTTP 500 sur le nom de groupe (PR #274) | P0 | Gilbert |
| TB-03 | HTML/JavaScript dans les champs texte (`<script>…`), griffonnage SQL (`' OR 1=1 --`) : vérifier l'affichage échappé et l'absence d'effet | P0 | Vahatra |
| TB-04 | Nombres extrêmes dans les champs numériques : 0, −1, nombre à 15 chiffres, décimales là où un entier est attendu, texte dans un champ nombre | P0 | Chaque responsable de module |
| TB-05 | POST sans jeton CSRF, avec un faux jeton, et avec le jeton d'une autre session : refus attendu | P0 | Iavo |
| TB-06 | Accès direct par URL sans connexion, et avec un rôle insuffisant (étudiant → page admin, professeur en lecture → écriture) : 403 propre | P0 | Iavo |

### Institution et configuration

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-07 | Création d'institution : nom vide, code avec espaces ou caractères illégaux, code en double, type d'unité inexistant | P0 | Ronhy |
| TB-08 | Période académique : doublon (année + terme), terme 0 ou négatif, nombre de périodes 0, année malformée | P0 | Tanjona |
| TB-09 | Programme et version : crédits négatifs, minimum > maximum, code en double, version sans période choisie dans la liste (PPL-5) | P0 | Tanjona |
| TB-10 | Cours : code en double, crédits 0 ou négatifs | P1 | Tanjona |

### Groupes, personnes, inscriptions

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-11 | Groupe : code en double, groupe parent = lui-même ou un de ses descendants (cycle dans l'arbre GRP-3), rattachement à une unité qui n'est pas la dernière entité | P0 | Gilbert |
| TB-12 | Inscription d'un étudiant inexistant, inactif, ou déjà inscrit dans le groupe (double inscription) | P0 | Gilbert |
| TB-13 | Personne : email malformé, email déjà utilisé, nom vide | P0 | Tanjona |
| TB-14 | Création par un administrateur de niveau hors de son unité (PPL-4) : refusé ; compte limité à une unité qui tente de voir les autres étudiants | P0 | Tanjona |

### Planification et salles

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-15 | Session : début après la fin, durée nulle ou négative, session dans le passé lointain | P0 | Miranto |
| TB-16 | Salle : capacité 0 ou négative ; groupe plus grand que la salle (QUA-3) refusé avec un message clair | P0 | Miranto (Vahatra QUA-3) |
| TB-17 | Conflits superposés salle / professeur / groupe : message lisible, pas seulement un badge rouge | P0 | Miranto |
| TB-18 | Enseignant ou salle inexistants (identifiants trafiqués dans le POST), double réservation simultanée (QUA-4) | P1 | Miranto (Vahatra QUA-4) |

### Évaluations, résultats, moyennes

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-19 | Évaluation : maximum 0 ou négatif, durée 0, titre vide | P0 | Fabien |
| TB-20 | Note supérieure au maximum, note négative, note à 3 décimales | P0 | Fabien |
| TB-21 | Statut `ABSENT` ou `EXCUSED` avec une note jointe ; note pour un étudiant non candidat ou non inscrit au groupe | P0 | Fabien |
| TB-22 | Double saisie de la même note pour le même étudiant sur la même évaluation | P1 | Fabien |
| TB-23 | Rattrapage créé **sans** session normale préalable : refusé (DEC-2) ; deuxième rattrapage en double | P0 | Christian |
| TB-24 | Moyenne du programme : calcul vérifié à la main pour les 3 règles (meilleure note, remplace, moyenne des deux), absent = 0, moyenne absente tant qu'une note manque | P0 | Fabien (+ Sergio pour la règle choisie) |

### Imports de fichiers

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-25 | Import étudiants : fichier CSV/XLSX/XML corrompu, vide, colonnes manquantes, doublons dans le fichier, emails invalides en double — rapport ligne par ligne, aucun import partiel caché (PPL-1) | P0 | Tanjona (Vahatra QUA-5) |
| TB-26 | Import habitants de notes : fichier invalide, notes hors plage, étudiants inconnus — même exigence ligne par ligne (ASM-2) | P0 | Fabien (Vahatra QUA-5) |
| TB-27 | Ancien format `.xls`, fichier renommé avec une fausse extension, très gros fichier | P1 | Tanjona / Fabien |

## Épic 2 — Parcours complets (workflow de bout en bout)

Chaque parcours est rejoué dans l'application réelle, avec les rôles
indiqués, sur ordinateur **et** téléphone (375 px).

| ID | Parcours | Priorité | Responsable |
|---|---|---|---|
| WF-01 | **Premier démarrage** : base vide → `/setup` (premier administrateur) → création de l'institution sans sidebar (SH-3) → première connexion | P0 | Mikajy / Ronhy |
| WF-02 | **Comptes par institution** : l'admin invite un professeur et un étudiant par email, invitations acceptées, menus filtrés selon le rôle, aucun compte hors de l'installation (DEC-1a) | P0 | Iavo |
| WF-03 | **Permissions modulares** : un compte `ACADEMIC_EDITOR` (mode custom, PR #267) ne voit et n'écrit que son module ; un compte en lecture seule ne voit aucun bouton d'écriture (R3) mais reçoit le 403 propre en POST direct | P0 | Iavo (Vahatra QUA-1) |
| WF-04 | **Année académique complète** : période → programme → version rattachée à sa période → cours et crédits → arbre de groupes (A → A1, A2 → A21) → étudiants inscrits dans les groupes feuilles → offre de cours → enseignant assigné | P0 | Tanjona / Gilbert |
| WF-05 | **Planification** : création d'une salle, planification d'une séance par listes déroulantes, emplois du temps par classe, par professeur (#298) et par salle, conflit volontaire lu et compris | P0 | Miranto / Vahatra |
| WF-06 | **Examen complet** : évaluation créée par un **professeur** (DEC-4) → session → candidats éligibles vérifiés → surveillants → réservation sans conflit → rattrapage seulement après la session normale | P0 | Christian |
| WF-07 | **Notes jusqu'à la moyenne** : saisie manuelle et import du fichier du professeur → vérification des lignes refusées → publication → moyenne du programme recalculée à la main pour les 3 règles de rattrapage et comparée, professeur qui change la règle de son programme sur la page des moyennes | P0 | Fabien / Christian |
| WF-08 | **Mobile** : WF-04 à WF-07 rejoués en 375 px : formulaires utilisables au doigt, tableaux empilés lisibles, aucun défilement horizontal de page, navigation clavier possible | P1 | Chaque responsable sur ses pages, Vahatra en vérification finale |
| WF-09 | **Redémarrage** : arrêter puis relancer l'application — les comptes, l'institution et les données créées pendant WF-01 à WF-07 sont toujours là, mot de passe inchangé | P1 | Mikajy |

## Épic 3 — Non-régression etrobustesse technique

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-28 | Migrations Flyway rejouées sur une base vide, puis sur une base déjà migrée (aucune version dupliquée, aucun fichier appliqué modifié) | P0 | Mikajy |
| TB-29 | Deux réservations simultanées de la même salle (dont un rattrapage) : une seule passe, contrainte en base effective (QUA-4) | P0 | Vahatra |
| TB-30 | Import d'un gros fichier (milliers de lignes) : durée acceptable, erreurs ligne par ligne, pas de perte silencieuse | P1 | Tanjona / Fabien |
| TB-31 | Listes paginées : première page, pages suivantes, filtre sans résultat — aucun retour à la première page après une action | P1 | Chaque responsable |
| TB-32 | Session expirée au milieu d'un long formulaire : retour au login sans perte silencieuse de la saisie en cours au-delà du comportement actuel documenté | P2 | Iavo |
| TB-33 | Messages FR/EN : chaque écran nouveau a ses deux textes, aucune clé affichée brute (`???cle???`) | P1 | Chaque responsable (test `MessagesBundleTest`) |

## Épic 4 — Sécurité

Tests d'attaque et de contournement, en plus des tests fonctionnels.
Responsable principal : **Iavo** (propriétaire sécurité), coordination
**Vahatra** ; chaque responsable de module rejoue les attaques sur ses
formulaires. Règle commune : une attaque réussie = échec P0, à corriger
avant fusion de la fonctionnalité concernée.

### Authentification et sessions

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-34 | Force brute sur le login : 5 identifiants faux en 5 minutes bloquent le compte, déblocage après 5 minutes (throttle existant) | P0 | Iavo |
| TB-35 | Mots de passe faibles à l'inscription et au changement : refus selon la politique en vigueur ; vérifier qu'aucun mot de passe n'apparaît en clair dans la base (format haché salé, salage différent par compte) | P0 | Iavo |
| TB-36 | Fixation de session : l'identifiant de session change après connexion ; l'ancien identifiant ne donne plus accès | P0 | Iavo |
| TB-37 | Session inactive 30 minutes : expiration, retour au login ; après déconnexion, le bouton Retour du navigateur ne ressert pas la page (cache `no-store` vérifié) | P1 | Iavo |
| TB-38 | Compte désactivé ou supprimé : connexion refusée, session déjà ouverte traitée selon le comportement documenté ; changement de mot de passe d'un autre compte en trafiquant les paramètres : refusé | P0 | Iavo |

### Autorisation (rôles, modules, périmètre)

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-39 | Matrice complète des rôles sur chaque route de chaque module, GET **et** POST : admin tout, professeur lecture + écriture évaluations seulement (DEC-4), étudiant limité à son espace même avec un rôle de lecture, rôles modulaires (`ACADEMIC_EDITOR`…) confinés à leur module, `SECURITY_MANAGER` limité à la page sécurité | P0 | Iavo / Vahatra (QUA-1) |
| TB-40 | Escalade de privilèges par les formulaires de compte : un non-admin qui POST `assignRoles`, `assignScope`, rôle `ADMIN` coché à la main, ou un code de rôle inventé — tous refusés ; un admin ne peut pas se retirer son propre rôle `ADMIN` ni désactiver le dernier administrateur actif | P0 | Iavo |
| TB-41 | Périmètre d'unité (PPL-4) : un compte limité à une unité ne voit ni ne crée des personnes hors de son unité, ni par la liste, ni par la recherche, ni en devinant des identifiants | P0 | Tanjona / Iavo |
| TB-42 | Contournement par alias de chemin : chemins encodés (`%2e%2e`), doubles barres obliques, point-virgule, casse différente, `/index.jsp` et autres alias de l'éditeur d'institution en POST sans `institution:write` — tous refusés | P0 | Iavo |
| TB-43 | Accès direct aux vues (`/WEB-INF/views/…`) et aux fichiers internes : introuvables ; réponse JSON 401/403 pour `/api/`, page HTML propre pour le navigateur, jamais de trace d'exception | P1 | Iavo |

### CSRF et méthodes HTTP

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-44 | POST sans jeton CSRF, avec un faux jeton, et avec le jeton d'une autre session : refus systématique sur **chaque** formulaire (création, suppression, changement de rôle, import, règle de rattrapage) | P0 | Iavo |
| TB-45 | Aucune action d'écriture ne passe en GET ; méthodes inattendues (PUT, DELETE, TRACE, OPTIONS) sur les pages d'action : refusées ou sans effet | P1 | Iavo |

### Injections (XSS, SQL, XXE, formules)

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-46 | XSS stocké : payloads (`<script>`, `<img onerror>`, `" onmouseover=`) dans noms, titres, codes, via les formulaires **et** via les imports — vérifier l'échappement dans les listes, détails, formulaires pré-remplis après erreur, et les suggestions de recherche (contexte JSON) | P0 | Vahatra |
| TB-47 | Injection SQL via les champs de recherche, filtres, paramètres d'URL (`type`, `course`, pagination) et le login : aucune donnée exposée, aucune erreur SQL affichée | P0 | Iavo |
| TB-48 | XXE dans les imports XML (étudiants, notes, configuration d'institution) : `DOCTYPE` avec entité externe refusé | P0 | Tanjona / Fabien |
| TB-49 | Injection de formule dans les cellules CSV/XLSX importées (`=cmd…`, `+2+2`, `@SUM…`) : les cellules sont stockées et réaffichées comme du texte, jamais interprétées | P1 | Tanjona / Fabien |

### Fichiers et imports

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-50 | Fichiers piégés : `.xls` ancien format, extension mensongère (un exécutable renommé `.csv`), fichier vide, fichier énorme, archive XLSX défectueuse ou « bombe » — refus propre, aucun plantage | P0 | Tanjona / Fabien |
| TB-51 | Import avec des notes/identités d'autres personnes mélangées, doublons internes en masse, encodages exotiques (UTF-16, BOM) : rapport ligne par ligne, rien d'écrit en silence | P1 | Vahatra (QUA-5) |

### Invitations, première installation, en-têtes

| ID | Test | Priorité | Responsable |
|---|---|---|---|
| TB-52 | Cycle de vie des invitations : jeton utilisé deux fois, jeton révoqué, jeton expiré (> 7 jours), jeton falsifié d'un caractère, invitation vers un email déjà inscrit — tous refusés proprement ; la propagation par groupe n'invite que les étudiants **actifs** du groupe | P0 | Iavo |
| TB-53 | Premier démarrage : une fois le premier administrateur créé, `/setup` ne permet plus de créer un second administrateur ; aucun compte par défaut n'existe dans le code ni dans les données livrées | P0 | Iavo / Mikajy |
| TB-54 | En-têtes et cookies : `X-Frame-Options: DENY` (page piégée en iframe refusée par le navigateur), `X-Content-Type-Options`, politique de contenu (CSP), cookie de session `HttpOnly`, absence de mise en cache des pages authentifiées | P1 | Iavo |
| TB-55 | Injection dans les journaux (CRLF) via un nom d'utilisateur ou un email contenant des retours à la ligne : les journaux restent sur une ligne et ne fabriquent pas de fausses entrées | P2 | Iavo |
| TB-56 | Revue des dépendances et secrets : aucune dépendance vulnérable connue non traitée dans le rapport de revue, aucun secret (`.env`, mots de passe, configuration d'institution locale) commité dans le dépôt | P1 | Mikajy |

## Ce que « fait » veut dire pour un item du backlog

1. Le scénario est rejoué dans l'application réelle (pas seulement lu
   dans le code) — captures d'écran ou notes de test dans la demande
   de fusion.
2. Les données illogiques n'ont rien sauvegardé de travers : on le
   vérifie en relisant la liste concernée après l'essai.
3. Si un bug est trouvé : correction dans la même demande de fusion
   quand elle est petite, sinon un nouvel item de ce backlog avec le
   lien vers la demande qui l'a trouvé.
4. Le statut de l'item est mis à jour ici (ou dans la demande de
   fusion qui le livre).

## Résultats d'exécution — 20 décembre 2026

Première passe réelle dans l'application lancée en conteneurs
(`compose.yaml`, base neuve migrée 40/40), via requêtes HTTP dans le
réseau Docker. Ce qui a été **effectivement vérifié** :

| Vérification | Résultat |
|---|---|
| En-têtes (`X-Frame-Options: DENY`, `nosniff`, CSP, `no-store`) et cookie `HttpOnly` (TB-54) | ✅ |
| API sans session = 401 JSON propre, page protégée = redirection login (TB-43) | ✅ |
| POST sans jeton CSRF = 403, y compris authentifié (TB-44) | ✅ |
| Setup : mot de passe court, confirmation différente, nom vide = 400 avec message, aucun compte créé (TB-01, TB-07, TB-35) | ✅ |
| Nom de 200 caractères accepté sans crash ; nom XSS (`<script>…`) refusé/échappé, pas de 500 (TB-02, TB-46) | ✅ |
| Fixation de session : l'identifiant change entre avant et après login (TB-36) | ✅ |
| `/setup` fermé après création du premier administrateur (TB-53) | ✅ |
| Login SQLi (`' OR 1=1 --`) et XSS réfléchi : échec propre, aucun 500, aucune session ouverte (TB-46, TB-47) | ✅ |
| Import XML : fichier XXE (`/etc/passwd`) rejeté sans fuite, XML malformé rejeté (TB-48) | ✅ |
| Import XML valide puis tableau de bord accessible (WF-01) | ✅ |
| Invitation : email invalide refusé ; invitation valide (jeton 64 caractères), mot de passe court au join refusé, join valide, **jeton réutilisé refusé (410)** (TB-52) | ✅ |
| Professeur : lit les personnes (200), écriture personnes refusée (403), page sécurité refusée (403) (TB-39, DEC-4) | ✅ |
| Suite automatisée unitaire complète sur le code fusionné : 1515 tests, 0 échec | ✅ |
| Tests conteneur/Testcontainers (117) | ⚠️ **Non exécutés dans cet environnement** : sautés automatiquement, Testcontainers ne peut pas joindre Docker depuis cette session. À rejouer sur une machine développeur (profil `container-tests`). |

Non encore rejoués en réel à cette passe (items du backlog à traiter
ensuite) : chaînes académiques complètes au navigateur (WF-03 à WF-08
en 375 px), throttle de login (TB-34, volontairement non déclenché pour
ne pas verrouiller l'IP de test), jeton d'invitation expiré/falsifié
(TB-52 reste), téléchargements/imports volumineux (TB-30),
redémarrage avec conservation des données (WF-09 — la base conteneur
de cette passe a été arrêtée, volumes conservés, à revérifier au
prochain lancement).
