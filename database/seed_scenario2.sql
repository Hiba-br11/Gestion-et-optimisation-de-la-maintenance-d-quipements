/*
 * Fichier : database/seed_scenario2.sql
 * Ordre   : Exécuter après schema.sql, reset.sql et seed_scenario1.sql
 * Objet   : Insertion des demandes initiales (Scénario 2) selon le schéma réel.
 */

USE maintenance_equipements;

START TRANSACTION;

-- D1 : Rania signale un problème sur le projecteur (Matériel)
INSERT INTO demandes (
    code_demande, equipement_id, demandeur_id,
    categorie, priorite, duree_estimee_h, statut, date_signalement
)
SELECT
    'D1',
    e.id,
    u.id,
    'materiel',
    'haute',
    2,
    'ouverte',
    '2026-11-02'
FROM equipements e
JOIN utilisateurs u ON u.identifiant_connexion = 'rania@maintenance.local'
WHERE e.designation = 'projecteur'
LIMIT 1;

-- D2 : Anis signale une coupure Wi-Fi (Réseau)
INSERT INTO demandes (
    code_demande, equipement_id, demandeur_id,
    categorie, priorite, duree_estimee_h, statut, date_signalement
)
SELECT
    'D2',
    e.id,
    u.id,
    'reseau',
    'critique',
    3,
    'ouverte',
    '2026-11-02'
FROM equipements e
JOIN utilisateurs u ON u.identifiant_connexion = 'anis@maintenance.local'
WHERE e.designation = 'point d''accès wifi'
LIMIT 1;

-- D3 : Sarra signale un incident logiciel (Logiciel)
INSERT INTO demandes (
    code_demande, equipement_id, demandeur_id,
    categorie, priorite, duree_estimee_h, statut, date_signalement
)
SELECT
    'D3',
    e.id,
    u.id,
    'logiciel',
    'haute',
    2,
    'ouverte',
    '2026-11-03'
FROM equipements e
JOIN utilisateurs u ON u.identifiant_connexion = 'sarra@maintenance.local'
WHERE e.designation = 'PC de la scolarité'
LIMIT 1;

-- D4 : Rania signale un problème sur l'imprimante (Matériel)
INSERT INTO demandes (
    code_demande, equipement_id, demandeur_id,
    categorie, priorite, duree_estimee_h, statut, date_signalement
)
SELECT
    'D4',
    e.id,
    u.id,
    'materiel',
    'normale',
    1,
    'ouverte',
    '2026-11-03'
FROM equipements e
JOIN utilisateurs u ON u.identifiant_connexion = 'rania@maintenance.local'
WHERE e.designation = 'imprimante'
LIMIT 1;

-- D5 : Anis signale un incident sur le serveur de fichiers (Réseau)
INSERT INTO demandes (
    code_demande, equipement_id, demandeur_id,
    categorie, priorite, duree_estimee_h, statut, date_signalement
)
SELECT
    'D5',
    e.id,
    u.id,
    'reseau',
    'normale',
    4,
    'ouverte',
    '2026-11-04'
FROM equipements e
JOIN utilisateurs u ON u.identifiant_connexion = 'anis@maintenance.local'
WHERE e.designation = 'serveur de fichiers'
LIMIT 1;

COMMIT;