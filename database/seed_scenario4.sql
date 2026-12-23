USE maintenance_equipements;

START TRANSACTION;

INSERT INTO indisponibilite (technicien_id, jour, motif)
SELECT t.id, '2026-11-06', 'Formation sécurité réseau'
FROM technicien t
WHERE t.prenom = 'Samir'
LIMIT 1;

-- ajouter une demande D6 (reseau, 4h) pour tester la détection de surcharge (> 8h/jour) le 2026-11-05
INSERT INTO demande (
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
FROM equipement e
JOIN utilisateur u ON u.email = 'sarra@maintenance.local'
WHERE e.designation = 'point d''accès wifi'
LIMIT 1;

COMMIT;