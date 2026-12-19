# Template et base fictive Université d'Antananarivo (test)

Modèle de test réaliste, pas une structure officielle exhaustive.
Données fictives seulement, mode démo explicite, jamais en production
par défaut.

## Relancement

```bash
./ops/dev/seed-ua-demo.sh --demo
```

La commande sauvegarde la base dans `backups/`, installe le template
`dess-app/src/main/resources/examples/universite-antananarivo-test.xml`
dans `config/institution.xml` (ancienne config sauvegardée), applique
les migrations, puis les seeds UA et le complément professeurs.
Rejouable sans doublons. Base acceptée : `dess_uiux` ou nom contenant
`demo`, `dev` ou `test`. Refus si `DESS_ENV=production`.

Reset des seules lignes seed UA, après sauvegarde :

```bash
./ops/dev/seed-ua-demo.sh --demo --reset-demo
```

## Contenu

- Université d'Antananarivo (modèle de test), Faculté des Sciences
  (Mention Informatique, Génie Logiciel L1 à M2, Réseaux, Mathématiques,
  Physique-Chimie), DEGS (Droit, Économie, Gestion), Médecine, Lettres
  et Sciences Humaines, ENS, ESPA, ESSA.
- Groupes de classe par niveau, étudiants fictifs inscrits programme et
  groupe, cours UE par niveau, offres de cours.
- Professeurs fictifs complets : Voary Rabe (Algorithmique,
  Développement web, Génie Logiciel), Jean Randria (Bases de données),
  un professeur par grande mention, co-enseignants, surveillances
  existantes, demandes de session seulement sur leurs cours.
- Examens UE1 liés au groupe et à la hiérarchie, sessions actives avec
  candidats éligibles, salles avec architecture.
- Aina Solo inscrite programme, groupe L1 et cours, examens cohérents.

## Comptes

Aucun mot de passe dans le code. Si `DESS_DEMO_PASSWORD` est défini
dans l'environnement au lancement, les comptes professeurs démo,
l'étudiant UA démo et les admins de périmètre Sciences et Informatique
sont créés ou mis à jour avec ce mot de passe haché. Sinon les comptes
ne sont pas touchés : utiliser un script de réinitialisation en saisie
cachée. Les comptes Voary Rabe et Aina Solo existants ne sont jamais
écrasés par le seed.
