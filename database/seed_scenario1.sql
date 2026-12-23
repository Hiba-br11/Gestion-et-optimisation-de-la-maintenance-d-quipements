USE maintenance_equipements;
START TRANSACTION; -- garantie une insertion atomique

INSERT INTO technicien (prenom) VALUES ('Samir'), ('Hela'), ('Walid');

-- Local dev seed passwords: see README / local dev docs (pattern <firstname>@2026).
INSERT INTO utilisateur (prenom, email, mot_de_passe_hash, role, technicien_id) VALUES
    ('Mehdi', 'mehdi@maintenance.local', '$2a$10$bDJXJHTW60hdvuq62lSD.O3jOJ8HSRVr84LxRyUfDuwX2dVvTrT6.', 'RESPONSABLE', NULL),
    ('Samir', 'samir@maintenance.local', '$2a$10$dpFkMRGLOd9ZlltwYY0mP.Ef6rsm6E1EVu03kBB5pa1JOu5CX59d2', 'TECHNICIEN', (SELECT id FROM technicien WHERE prenom = 'Samir')),
    ('Hela',  'hela@maintenance.local',  '$2a$10$TbUpompJREk.gKfmVEKJI.5fBEcxS0MkbpmdS6IVYYCovfpxYx1Qu', 'TECHNICIEN', (SELECT id FROM technicien WHERE prenom = 'Hela')),
    ('Walid', 'walid@maintenance.local', '$2a$10$EDh3A7LbArtFEV5bsjV0wOHgo4RjLiZzSxT0YNKmVSEz7KNr/JX7K', 'TECHNICIEN', (SELECT id FROM technicien WHERE prenom = 'Walid')),
    ('Rania', 'rania@maintenance.local', '$2a$10$wqSGt7Pp62/.rr7EvCi4quFtFtr5w3RbdPD9dNlSBSm036MJPlpb.', 'DEMANDEUR', NULL),
    ('Anis',  'anis@maintenance.local',  '$2a$10$4zIKM9Rb5QXivndEb7rt4eY2yCFl8Bp9yl6X2v3X2Xens5cCFZ7PK', 'DEMANDEUR', NULL),
    ('Sarra', 'sarra@maintenance.local', '$2a$10$j47aieOeEhx0IhmRRQIV0eYoSQutGfGkwSOf3gzSRIAerVcE7lB7m', 'DEMANDEUR', NULL);

--    Samir : reseau, materiel
--    Hela  : materiel, logiciel
--    Walid : logiciel
INSERT INTO technicien_competence (technicien_id, competence)
SELECT t.id, 'RESEAU' FROM technicien t WHERE t.prenom = 'Samir'
UNION ALL SELECT t.id, 'MATERIEL' FROM technicien t WHERE t.prenom = 'Samir'
UNION ALL SELECT t.id, 'MATERIEL' FROM technicien t WHERE t.prenom = 'Hela'
UNION ALL SELECT t.id, 'LOGICIEL' FROM technicien t WHERE t.prenom = 'Hela'
UNION ALL SELECT t.id, 'LOGICIEL' FROM technicien t WHERE t.prenom = 'Walid';

INSERT INTO equipement (designation, lieu) VALUES
    ('serveur de fichiers', 'salle des serveurs'),
    ('imprimante', 'salle B'),
    ('projecteur', 'salle A'),
    ('point d''accès wifi', 'bloc C'),
    ('PC de la scolarité', 'administration'),
    ('poste de travail', 'salle C');

COMMIT;