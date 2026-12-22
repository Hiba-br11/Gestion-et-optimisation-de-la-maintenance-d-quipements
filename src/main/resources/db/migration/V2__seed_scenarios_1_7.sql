USE maintenance_equipements;

START TRANSACTION;

INSERT INTO technicien (id, prenom) VALUES
    (2, 'Samir'),
    (3, 'Hela'),
    (4, 'Walid');

-- Local dev seed passwords: see README / local dev docs (pattern <firstname>@2026).
INSERT INTO utilisateur (id, nom_complet, identifiant_connexion, mot_de_passe_hash, role, technicien_id) VALUES
    (1, 'Mehdi', 'mehdi@maintenance.local', '$2a$10$bDJXJHTW60hdvuq62lSD.O3jOJ8HSRVr84LxRyUfDuwX2dVvTrT6.', 'responsable_maintenance', NULL),
    (2, 'Samir', 'samir@maintenance.local', '$2a$10$dpFkMRGLOd9ZlltwYY0mP.Ef6rsm6E1EVu03kBB5pa1JOu5CX59d2', 'technicien', 2),
    (3, 'Hela', 'hela@maintenance.local', '$2a$10$TbUpompJREk.gKfmVEKJI.5fBEcxS0MkbpmdS6IVYYCovfpxYx1Qu', 'technicien', 3),
    (4, 'Walid', 'walid@maintenance.local', '$2a$10$EDh3A7LbArtFEV5bsjV0wOHgo4RjLiZzSxT0YNKmVSEz7KNr/JX7K', 'technicien', 4),
    (5, 'Rania', 'rania@maintenance.local', '$2a$10$wqSGt7Pp62/.rr7EvCi4quFtFtr5w3RbdPD9dNlSBSm036MJPlpb.', 'demandeur', NULL),
    (6, 'Anis', 'anis@maintenance.local', '$2a$10$4zIKM9Rb5QXivndEb7rt4eY2yCFl8Bp9yl6X2v3X2Xens5cCFZ7PK', 'demandeur', NULL),
    (7, 'Sarra', 'sarra@maintenance.local', '$2a$10$j47aieOeEhx0IhmRRQIV0eYoSQutGfGkwSOf3gzSRIAerVcE7lB7m', 'demandeur', NULL);

INSERT INTO technicien_competence (technicien_id, competence) VALUES
    (2, 'RESEAU'),
    (2, 'MATERIEL'),
    (3, 'MATERIEL'),
    (3, 'LOGICIEL'),
    (4, 'LOGICIEL');

INSERT INTO equipement (id, designation, lieu) VALUES
    (1, 'serveur de fichiers', 'salle des serveurs'),
    (2, 'imprimante', 'salle B'),
    (3, 'projecteur', 'salle A'),
    (4, 'point d''accès wifi', 'bloc C'),
    (5, 'PC de la scolarité', 'administration'),
    (6, 'poste de travail', 'salle C');

INSERT INTO indisponibilite (jour, motif, technicien_id) VALUES
    ('2026-11-23', 'Formation sécurité réseau', 3);

INSERT INTO demande (
    id, code_demande, equipement_id, demandeur_id, technicien_id,
    categorie, priorite, duree_estimee_h, statut,
    date_signalement, date_planifiee, date_fin
) VALUES
    (1, 'D1', 6, 7, 2, 'materiel', 'normale', 2, 'terminee', '2026-11-02', '2026-11-09', '2026-11-09'),
    (2, 'D2', 1, 6, NULL, 'reseau', 'haute', 3, 'ouverte', '2026-11-20', NULL, NULL),
    (3, 'D3', 2, 7, NULL, 'materiel', 'normale', 2, 'ouverte', '2026-11-20', NULL, NULL),
    (4, 'D4', 1, 6, 2, 'reseau', 'normale', 6, 'en_cours', '2026-11-20', '2026-11-23', NULL),
    (5, 'D5', 2, 5, NULL, 'materiel', 'basse', 4, 'ouverte', '2026-11-09', NULL, NULL),
    (6, 'D6', 1, 6, 2, 'reseau', 'critique', 6, 'assignee', '2026-11-13', '2026-11-16', NULL),
    (7, 'D7', 3, 7, 3, 'materiel', 'normale', 3, 'assignee', '2026-11-10', '2026-11-16', NULL),
    (8, 'D8', 5, 5, 3, 'logiciel', 'haute', 5, 'assignee', '2026-11-12', '2026-11-16', NULL),
    (9, 'D9', 4, 6, NULL, 'reseau', 'normale', 4, 'ouverte', '2026-11-11', NULL, NULL);

INSERT INTO compte_rendu (demande_id, cause_panne, action_realisee, duree_reelle_h) VALUES
    (1, 'Alimentation défectueuse', 'Remplacement', 2);

COMMIT;
