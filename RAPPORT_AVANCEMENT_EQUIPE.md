# Rapport d'avancement de l'équipe

**Mini-projet : Gestion et optimisation de la maintenance d'équipements**
**Équipe :** Eya, Omar, Hiba, Meriem, Mohamed, Maha
**Date du rapport :** 6 décembre 2026
**Périmètre de vérification :** dossier `attachements/` (cahier des charges `sujet2` et planning de l'équipe) et dépôt Git local/distant (`git branch -a`, `git log --all`, `git ls-tree` sur chaque branche).

> Note de transparence : ce rapport ne s'appuie que sur les documents fournis et sur l'état réellement présent sur Git. Il n'a modifié aucun fichier de code, de base de données ni du dossier `attachements/`. Le dossier `attachements/` est bien **non suivi** par Git (untracked) et n'a pas été ajouté.

---

## 1. Contexte et résumé exécutif

### 1.1 Rappel du sujet (cahier des charges)

L'application doit permettre à un établissement (faculté, entreprise, centre de formation) de gérer la maintenance de son parc d'équipements (réseau, matériel informatique, logiciels) et d'**optimiser l'affectation des interventions** aux techniciens.

Trois rôles aux droits différents sont prévus : **demandeur**, **technicien**, **responsable de maintenance**. Le socle fonctionnel obligatoire comprend :

- la gestion des entités (équipements, techniciens avec compétences et indisponibilités, demandes) avec ajout/modification/suppression ;
- l'authentification et le contrôle d'accès par rôle, avec mots de passe hachés ;
- les règles de gestion : catégorie = compétence requise, 4 priorités (critique 8/1 j, haute 4/3 j, normale 2/7 j, basse 1/14 j), durée estimée entre 1 et 8 h, capacité de 8 h/jour par technicien, indisponibilités, statuts (ouverte, assignée, en cours, terminée, annulée) et transitions, annulation, compte rendu obligatoire, visibilité par rôle, dates de signalement/fin saisies ;
- la génération automatique d'une planification optimisée (score = poids × (1 + jours d'attente), algorithme glouton, comparaison avec l'ordre d'arrivée, puis recherche locale), modifiable avant validation ;
- le planning interactif par technicien et par jour ;
- la détection et la gestion des conflits (compétence, indisponibilité, capacité, compte rendu manquant, transitions illégales) ;
- les notifications par mails automatiques ;
- les statistiques et tableaux de bord.

Contraintes techniques : **front-end HTML/CSS/JavaScript**, **back-end Java**, **base MySQL**, **mots de passe hachés** et **accès aux écrans contrôlé selon le rôle**. Des fonctionnalités optionnelles sont possibles.

### 1.2 Répartition cible (planning de l'équipe)

| Membre | Tâche cible |
|---|---|
| Eya | Base de données et sécurité (script MySQL, données de test des scénarios, authentification, BCrypt, contrôle d'accès par rôle) |
| Omar | Demandes et règles de gestion (CRUD, durées, statuts/transitions, annulation, compte rendu, visibilité par rôle) + module statistiques |
| Hiba | Gestion des entités (back) : CRUD équipements, techniciens (compétences, indisponibilités), utilisateurs |
| Meriem | Algorithme d'optimisation (score, glouton, comparaison avec l'ordre d'arrivée, recherche locale), Java pur testable sans base |
| Mohamed | Conflits, planning (back) et mails (détection des conflits, API du planning, envoi automatique des mails) |
| Maha | Front-end (connexion, formulaires, planning interactif, tableaux de bord, appels à l'API) |

### 1.3 Synthèse de l'avancement global

**Ce qui est livré et fusionné sur `main` :**
- le **socle base de données** (schéma MySQL, diagramme ER, scripts de seed des scénarios 1 à 7) et la **sécurité côté PHP** (`security/auth_rbac.php` : authentification BCrypt via `password_verify`, sessions sécurisées, contrôle d'accès par rôle et garde-fous métier) — lot d'Eya ;
- le **CRUD back-end des entités** (équipements, techniciens avec compétences et indisponibilités, utilisateurs avec hachage BCrypt) en Spring Boot — lot d'Hiba.

**Ce qui est partiel :**
- **Algorithme d'optimisation** (Meriem) : seules les **classes de modèle** existent sur `origin/algo-optimisation` ; aucun algorithme glouton, aucune recherche locale, aucun calcul de score ni comparaison n'est encore poussé ;
- **Front-end** (Maha) : seulement les pages **accueil, connexion, inscription** sur `origin/feature/frontend`, **non fusionnées** ; les pages cibles (responsable, technicien, demandeur, planning, tableaux de bord) et les endpoints API appelés n'existent pas.

**Ce qui n'est pas encore poussé sur Git :**
- le module **demandes / règles de gestion / statistiques** (Omar) : `Non encore poussé sur Git` ;
- le module **conflits / planning / mails** (Mohamed) : `Non encore poussé sur Git`.

**Conclusion :** le socle « données + une partie du back + briques de sécurité » est amorcé, mais le **cœur métier** (demandes, planification optimisée, conflits, mails, statistiques) et le **front-end applicatif** restent à réaliser ou à intégrer. Un point d'attention majeur existe sur l'**alignement entre le schéma MySQL et les entités JPA** ainsi que sur le **choix technologique de l'authentification** (PHP vs Java), qui conditionnent l'intégration.

---

## 2. Tableau récapitulatif par membre de l'équipe

| Membre | Module / Responsabilité | Livrables attendus (cahier des charges) | Livrables vérifiés sur Git (branches & fichiers) | Reste à faire | Statut |
|---|---|---|---|---|---|
| **Eya** | Base de données et sécurité | Script MySQL, données de test des scénarios 1 à 7, authentification, hachage BCrypt, contrôle d'accès par rôle | Branches `feat/database-security` et `feat/security-rbac` (fusionnées via PR #2 sur `main`). Fichiers : `database/schema.sql`, `database/schema.md`, `database/seed_scenario1.sql` … `seed_scenario4.sql`, `database/seed_scenarios_5_7.sql`, `security/auth_rbac.php`. Hachage BCrypt aussi présent côté Java (`config/PasswordConfig.java`, `UtilisateurService.java`) | Remplir et committer `database/reset.sql` (vide sur Git), aligner le contenu des seeds avec les demandes D1–D9 du cahier, porter l'authentification/RBAC dans le back Java (aujourd'hui en PHP) | **Livré et fusionné sur `main`** (à consolider) |
| **Hiba** | Gestion des entités (back) | CRUD équipements, techniciens (compétences, indisponibilités), utilisateurs | Branche `feature/entites` fusionnée via PR #1 sur `main`. Contrôleurs `EquipementController`, `TechnicienController`, `UtilisateurController` ; services, repositories, entités (`Equipement`, `Technicien`, `Utilisateur`, `Indisponibilite`, `Competence`, `Role`), DTO, `GestionErreurs`, hachage BCrypt | Aligner les entités JPA sur `schema.sql`, ajouter les endpoints d'authentification, ajouter des tests | **Livré et fusionné sur `main`** (périmètre entités uniquement) |
| **Meriem** | Algorithme d'optimisation | Score, glouton, comparaison avec l'ordre d'arrivée, recherche locale ; code Java pur testable sans base | Branche `origin/algo-optimisation` : module `optimisation/` (`pom.xml`), classes `Categorie`, `Priorite`, `Demande`, `Technicien`, `Affectation`, `Planification`, et `SmokeTest` (test trivial 2+2). **Aucun algorithme ni calcul de score** | Implémenter le score `poids × (1 + jours d'attente)`, l'algorithme glouton (tri + règles d'égalité), la comparaison avec l'ordre d'arrivée, la recherche locale ; écrire les tests des scénarios 5 et 7 ; brancher au back | **Partiel (modèle uniquement)** |
| **Maha** | Front-end | Pages HTML/CSS/JS : connexion, formulaires, planning interactif, tableaux de bord, appels à l'API | Branche `origin/feature/frontend` (**non fusionnée**) : `templates/acceuil.html`, `connexion.html`, `inscription.html`, `static/css/style.css`, `auth.css`, `static/js/script.js`, `auth.js`, images, `AccueilController.java` | Créer les pages responsable/technicien/demandeur, le planning et les tableaux de bord ; brancher les formulaires sur les API métier et d'authentification ; fusionner dans `main` | **Partiel (maquette accueil/auth)** |
| **Omar** | Demandes et règles de gestion + statistiques | CRUD demandes, durée 1–8 h, statuts et transitions, annulation, compte rendu obligatoire, visibilité par rôle ; module statistiques | **Aucune branche ni fichier dédié** sur Git. Seuls des éléments partiels existent dans `security/auth_rbac.php` (visibilité par rôle, garde-fous d'affectation/clôture) | Intégralité du module demandes + règles de gestion + statistiques (entités, services, API, requêtes SQL de synthèse) | **Non encore poussé sur Git** |
| **Mohamed** | Conflits, planning (back) et mails | Détection des conflits (compétence, indisponibilité, capacité 8 h), API du planning, envoi automatique des mails | **Aucune branche ni fichier dédié** sur Git | Détection des conflits, API du planning, service d'envoi de mails, intégration avec l'algorithme d'optimisation | **Non encore poussé sur Git** |

---

## 3. Analyse détaillée par lot technique

### 3.1 Base de données et scénarios de test (`database/`)

**Livré et présent sur `main` :**

- `database/schema.sql` : crée la base `maintenance_equipements` et **7 tables** — `utilisateurs`, `competences`, `technicien_competences`, `indisponibilites_techniciens`, `equipements`, `demandes`, `comptes_rendus`.
  - `utilisateurs` : `nom_complet`, `identifiant_connexion` (unique), `mot_de_passe_hash`, `role` ENUM(`demandeur`, `technicien`, `responsable_maintenance`).
  - `demandes` : `code_demande` (unique), catégorie ENUM, priorité ENUM, `duree_estimee_h` avec contrainte `CHECK (BETWEEN 1 AND 8)`, statut ENUM, dates de signalement/planification/fin, clés étrangères vers équipement, demandeur et technicien, index de performance.
  - `comptes_rendus` : `demande_id` unique (relation 1–1), `cause_panne`, `action_realisee`, `duree_reelle_h` avec `CHECK (> 0)`.
  - Contraintes d'intégrité cohérentes (`ON DELETE CASCADE` / `RESTRICT` / `SET NULL`) et commentaires explicatifs.
- `database/schema.md` : diagramme ER (Mermaid) documentant toutes les tables et relations.
- Scripts de données de test : `seed_scenario1.sql` (7 utilisateurs, compétences, 6 équipements), `seed_scenario2.sql` (demandes D1–D5), `seed_scenario3.sql` (affectations et planifications), `seed_scenario4.sql` (indisponibilité de Samir + D6), `seed_scenarios_5_7.sql` (changements de statut, comptes rendus, annulation D6). Les scénarios 1 à 7 sont donc **couverts par des scripts**.

**Points d'attention / reste à faire :**

- `database/reset.sql` est **suivi par Git mais vide dans les commits** (blob de taille 0 sur `main`). Son contenu (TRUNCATE des tables + réinsertion des compétences) n'existe que comme **modification locale non commitée** dans l'arbre de travail. Il doit être committé.
- **Écart avec le cahier des charges** : les données des seeds ne reproduisent pas exactement les demandes du sujet. Par exemple, dans le cahier D1 est « matériel, priorité normale, 2 h » alors que `seed_scenario2.sql` la crée en « priorité haute » ; les scénarios 5 à 7 réutilisent des demandes D1/D3/D6 au lieu des D5–D9 du sujet. Il faut **aligner les seeds sur la numérotation et les valeurs exactes** (D1 à D9) pour que les scénarios soient validables à l'identique.
- Les mots de passe des seeds sont bien stockés **hachés (BCrypt, préfixe `$2y$`)** : aucun mot de passe n'est lisible en clair, conformément à l'exigence.

### 3.2 Sécurité, authentification BCrypt et contrôle d'accès RBAC (`security/`)

**Livré et présent sur `main` :** `security/auth_rbac.php` (PHP 8, `strict_types`) fournit :

- `getDbConnection()` : connexion PDO MySQL (`maintenance_equipements`), erreurs en exception, requêtes préparées natives.
- `startSecureSession()` : cookie de session `httponly`, `samesite=Lax` ; `authenticateUser()` vérifie le mot de passe via `password_verify` (compatible BCrypt) puis fait `session_regenerate_id(true)` ; `logoutUser`, `getCurrentUser`.
- `requireRole()` / `assertUserRole()` : contrôle d'accès par rôle (401 si non authentifié, 403 si rôle non autorisé).
- `getVisibleDemandes()` : **visibilité par rôle** — le responsable voit tout, le technicien uniquement ses interventions affectées (`WHERE d.technicien_id = :user_id`), le demandeur uniquement ses propres demandes (`WHERE d.demandeur_id = :user_id`).
- Garde-fous métier : `assertCanAssignDemande` (responsable seulement, refuse les demandes terminées/annulées), `assertCanSubmitCompteRendu` (technicien propriétaire, statut assignée/en cours), `assertCanCloseDemande` (responsable, exige un compte rendu existant, sinon 422).

**Côté Java :** `config/PasswordConfig.java` expose un `BCryptPasswordEncoder`, et `UtilisateurService` hache systématiquement le mot de passe à la création/modification. Le hachage BCrypt est donc présent des deux côtés.

**Points d'attention / reste à faire :**

- **Incohérence d'architecture** : la sécurité est implémentée en **PHP**, alors que le back-end est en **Java Spring Boot**. Il n'existe **aucun endpoint d'authentification Java** (`/api/auth/login`, `/api/auth/register` appelés par le front n'existent pas), ni configuration Spring Security. Il faut **porter la logique de `auth_rbac.php` côté Java** (filtres/intercepteurs, session ou JWT, annotations de rôle) et l'intégrer aux contrôleurs REST.
- `application.properties` contient un **identifiant/mot de passe MySQL en clair (`root`/`root`)** committé. À externaliser (variables d'environnement / `application-local.properties`, déjà ignoré) avant livraison.

### 3.3 Entités / Backend (Hiba)

**Livré et présent sur `main`** (Spring Boot 3.5.7, Java 17) :

- Entités JPA : `Utilisateur` (prénom, email unique, mot de passe haché, `Role`, lien optionnel vers `Technicien`), `Technicien` (prénom, `Set<Competence>` via `@ElementCollection`, liste d'`Indisponibilite`), `Equipement` (désignation, lieu), `Indisponibilite` (date, motif, technicien, contrainte d'unicité technicien+jour), enums `Role` (DEMANDEUR, TECHNICIEN, RESPONSABLE) et `Competence` (RESEAU, MATERIEL, LOGICIEL).
- Contrôleurs REST : `EquipementController` (`/api/equipements`, CRUD complet), `TechnicienController` (`/api/techniciens`, CRUD + ajout/suppression d'indisponibilités), `UtilisateurController` (`/api/utilisateurs`, CRUD avec DTO et mot de passe haché).
- Services avec validation métier et `GestionErreurs` (gestionnaire global : erreurs métier, validation Bean, JSON illisible, violation de contrainte) ; protections (suppression d'un technicien lié à un compte refusée, unicité d'indisponibilité, e-mail déjà utilisé, technicien déjà rattaché).

**Points d'attention / reste à faire :**

- **Aucune entité `Demande` ni `CompteRendu`** côté Java : le CRUD des demandes, les statuts/transitions et le compte rendu (lot d'Omar) ne sont pas présents dans le back.
- **Désalignement schéma SQL ↔ JPA** : `schema.sql` utilise `nom_complet`, `identifiant_connexion`, `mot_de_passe_hash` et une table `competences` normalisée, tandis que les entités JPA utilisent `prenom`, `email`, `motDePasseHash` et une table `technicien_competence`. Les noms de base diffèrent aussi (`maintenance_equipements` dans le SQL vs `maintenance_db` dans `application.properties`), avec `spring.jpa.hibernate.ddl-auto=update`. En l'état, Hibernate risque de créer un **schéma parallèle** au lieu d'utiliser `schema.sql`. Il faut **choisir une source de vérité** (mapping JPA aligné sur `schema.sql` ou migration Flyway/Liquibase) et harmoniser les noms de rôles (`RESPONSABLE` vs `responsable_maintenance`).
- Aucun endpoint d'authentification ni de sécurité Spring ; aucun test automatisé poussé pour ce module.

### 3.4 Algorithme d'optimisation (Meriem)

**Livré sur `origin/algo-optimisation` :** un module Maven autonome (`optimisation/`, Java 21, JUnit 5) contenant la **modélisation** :

- `Priorite` : CRITIQUE(8, 1 j), HAUTE(4, 3 j), NORMALE(2, 7 j), BASSE(1, 14 j) — poids et délai maximal corrects.
- `Demande` : identifiant, catégorie, priorité (modifiable pour le scénario 7), durée validée entre 1 et 8 h, date de signalement.
- `Technicien` : compétences, indisponibilités, capacité journalière `8`, tests `aCompetence` / `estDisponible`.
- `Affectation` (record) et `Planification` (affectations, demandes non affectées, valeur totale, `getNbCritiquesNonTraitees`).
- `SmokeTest` : vérifie seulement que JUnit fonctionne (`assertEquals(4, 2+2)`).

**Reste à faire (cœur du lot absent) :**

- Calcul du **score** `poids × (1 + jours d'attente)`.
- **Algorithme glouton** : tri par score décroissant (égalité : signalement le plus ancien), affectation au technicien compétent, disponible, de plus faible charge, dont la capacité restante suffit (égalité : ordre alphabétique des prénoms).
- **Comparaison** avec le traitement par ordre d'arrivée (valeur totale et nombre de demandes critiques non traitées).
- **Recherche locale** (déplacement/échange si la valeur augmente).
- **Tests** sur les scénarios 5 et 7 (valeurs attendues : glouton 66 vs ordre d'arrivée 54, recherche locale 74, puis 86 après repriorisation de D5).
- **Intégration** au back Spring (le module est aujourd'hui isolé, avec un `pom.xml` séparé).

### 3.5 Interface Frontend (Maha)

**Livré sur `origin/feature/frontend` (branche non fusionnée) :**

- `templates/acceuil.html` : page d'accueil marketing (hero, problèmes/solution, fonctionnalités, onglets, statistiques).
- `templates/connexion.html` et `templates/inscription.html` : formulaires de connexion et d'inscription.
- `static/css/style.css`, `static/css/auth.css`, `static/js/script.js` (thème clair/sombre, menu mobile, onglets), `static/js/auth.js`, images, et `AccueilController.java` (routes `/`, `/connexion`, `/inscription`).
- `auth.js` appelle `POST /api/auth/login` et `POST /api/auth/register`, puis redirige selon le rôle vers `/responsable/tableau-de-bord.html`, `/technicien/interventions.html`, `/demandeur/mes-demandes.html`.

**Reste à faire :**

- Les **endpoints `/api/auth/login` et `/api/auth/register` n'existent pas** côté back Java : la connexion/inscription est actuellement non fonctionnelle.
- Les **pages cibles de redirection n'existent pas** (tableau de bord responsable, interventions technicien, mes demandes demandeur, `/invite.html`).
- Aucune page de **planning interactif**, de **tableaux de bord** ni de **formulaires métier** (demandes, équipements, techniciens) branchés sur l'API.
- La branche n'est **pas fusionnée** dans `main` et n'est pas alignée sur les chemins d'API réels du back.

---

## 4. Points d'intégration, dépendances et prochaines étapes

### 4.1 Dépendances entre lots

- **Base de données (Eya) → Back-end (Hiba) → Demandes/planning (Omar, Mohamed)** : le schéma `database/schema.sql` est la référence fonctionnelle, mais il n'est pas encore la source utilisée par JPA. Tant que l'alignement schéma/entités n'est pas fait, les modules demandes et planning ne pourront pas s'appuyer sur une base fiable.
- **Sécurité (Eya) → Front-end (Maha) et Back-end** : `security/auth_rbac.php` définit les règles (authentification, visibilité par rôle, garde-fous affectation/compte rendu/clôture) qu'il faut **réimplémenter en Java** et exposer via les endpoints attendus par le front.
- **Algorithme (Meriem) → Planning/Conflits (Mohamed) et Demandes (Omar)** : le module d'optimisation doit consommer les demandes réelles (catégorie, priorité, durée, date) et les techniciens réels (compétences, indisponibilités) pour produire la planification ; il doit être intégré comme dépendance du back.
- **Front-end (Maha) → ensemble des API** : dépend des endpoints d'authentification (Eya/back), des CRUD (Hiba), des demandes/statistiques (Omar) et du planning (Mohamed).

### 4.2 Actions prioritaires avant soutenance / livraison

1. **Aligner schéma MySQL et mapping JPA** : choisir une source de vérité unique, harmoniser les noms de base (`maintenance_equipements` vs `maintenance_db`), de colonnes (`nom_complet`/`identifiant_connexion` vs `prenom`/`email`) et de rôles (`RESPONSABLE` vs `responsable_maintenance`) ; désactiver `ddl-auto=update` en production au profit d'un script de migration.
2. **Porter l'authentification/RBAC en Java** (Spring Security) et exposer `/api/auth/login`, `/api/auth/register` attendus par le front ; réutiliser les règles de `auth_rbac.php` (visibilité par rôle, garde-fous).
3. **Committer `database/reset.sql`** et **aligner les seeds** sur les demandes D1–D9 exactes du cahier des charges (numérotation, priorités, durées, dates).
4. **Implémenter le module Demandes + règles de gestion + statistiques (Omar)** : entité `Demande`, `CompteRendu`, transitions de statut, annulation, durée 1–8 h, compte rendu obligatoire, requêtes statistiques.
5. **Implémenter le module Conflits + Planning + Mails (Mohamed)** : détection des trois conflits, API du planning, service d'e-mails (SMTP), intégration de l'algorithme.
6. **Finaliser l'algorithme (Meriem)** : score, glouton, comparaison avec l'ordre d'arrivée, recherche locale, tests des scénarios 5 et 7, puis intégration au back.
7. **Compléter et fusionner le front-end (Maha)** : pages planning/tableaux de bord/formulaires, branchement sur les API réelles, suppression des chemins inexistants, fusion dans `main`.
8. **Sécuriser la configuration** : retirer `root`/`root` de `application.properties` (utiliser `application-local.properties` ou des variables d'environnement).
9. **Maintenir `attachements/` hors du dépôt** (déjà untracked) et ajouter une règle d'exclusion pour éviter un ajout accidentel.

### 4.3 État du dépôt au moment du rapport

- Branche courante : `feat/security-rbac` (à jour avec `origin/feat/security-rbac`).
- `main` pointe sur le merge de la PR #2 (`feat/database-security`), qui inclut base de données, sécurité et back-end entités.
- Branches distantes existantes : `main`, `feat/database-security`, `feat/security-rbac`, `feature/entites`, `feature/frontend`, `algo-optimisation`.
- Arbre de travail : `database/reset.sql` présente une **modification non commitée** (contenu du script de réinitialisation) ; `attachements/` est **non suivi** (untracked) et **non ignoré**.
- Aucune branche ni fichier pour les lots d'**Omar** et de **Mohamed** : `Non encore poussé sur Git`.
