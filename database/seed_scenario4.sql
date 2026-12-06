

USE maintenance_equipements;

START TRANSACTION;


INSERT INTO indisponibilites_techniciens (technicien_id, date_indisponibilite, motif)
SELECT u.id, '2026-11-06', 'Formation sécurité réseau'
FROM utilisateurs u
WHERE u.identifiant_connexion = 'samir@maintenance.local'
LIMIT 1;

-- ajouter une demande D6 (reseau, 4h) pour tester la détection de surcharge (> 8h/jour) le 2026-11-05
INSERT INTO demandes (
    code_demande, equipement_id, demandeur_id,
    categorie, priorite, duree_estimee_h, statut, date_signalement
)
SELECT
    'D6',
    e.id,
    u.id,
    'reseau',
    'haute',
    4,
    'ouverte',
    '2026-11-04'
FROM equipements e
JOIN utilisateurs u ON u.identifiant_connexion = 'sarra@maintenance.local'
WHERE e.designation = 'point d''accès wifi'
LIMIT 1;

COMMIT;