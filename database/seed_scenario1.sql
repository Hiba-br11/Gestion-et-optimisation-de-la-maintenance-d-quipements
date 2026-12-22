USE maintenance_equipements;
START TRANSACTION;--garantie une insertion atomique

-- S'assurer que les 3 compétences existent (utile si le script est lancé seul)
INSERT IGNORE INTO competences (libelle) VALUES
    ('reseau'),
    ('materiel'),
    ('logiciel');

-- Local dev seed passwords: see README / local dev docs (pattern <firstname>@2026).
INSERT INTO utilisateurs (nom_complet, identifiant_connexion, mot_de_passe_hash, role) VALUES
    ('Mehdi', 'mehdi@maintenance.local', '$2a$10$bDJXJHTW60hdvuq62lSD.O3jOJ8HSRVr84LxRyUfDuwX2dVvTrT6.', 'responsable_maintenance'),
    ('Samir', 'samir@maintenance.local', '$2a$10$dpFkMRGLOd9ZlltwYY0mP.Ef6rsm6E1EVu03kBB5pa1JOu5CX59d2', 'technicien'),
    ('Hela',  'hela@maintenance.local',  '$2a$10$TbUpompJREk.gKfmVEKJI.5fBEcxS0MkbpmdS6IVYYCovfpxYx1Qu',  'technicien'),
    ('Walid', 'walid@maintenance.local', '$2a$10$EDh3A7LbArtFEV5bsjV0wOHgo4RjLiZzSxT0YNKmVSEz7KNr/JX7K', 'technicien'),
    ('Rania', 'rania@maintenance.local', '$2a$10$wqSGt7Pp62/.rr7EvCi4quFtFtr5w3RbdPD9dNlSBSm036MJPlpb.', 'demandeur'),
    ('Anis',  'anis@maintenance.local',  '$2a$10$4zIKM9Rb5QXivndEb7rt4eY2yCFl8Bp9yl6X2v3X2Xens5cCFZ7PK',  'demandeur'),
    ('Sarra', 'sarra@maintenance.local', '$2a$10$j47aieOeEhx0IhmRRQIV0eYoSQutGfGkwSOf3gzSRIAerVcE7lB7m', 'demandeur');

--    Samir : reseau, materiel
--    Hela  : materiel, logiciel
--    Walid : logiciel
INSERT IGNORE INTO technicien_competences (technicien_id, competence_id)
SELECT u.id, c.id
FROM utilisateurs u
JOIN competences c ON (
    (u.identifiant_connexion = 'samir@maintenance.local' AND c.libelle IN ('reseau', 'materiel'))
 OR (u.identifiant_connexion = 'hela@maintenance.local'  AND c.libelle IN ('materiel', 'logiciel'))
 OR (u.identifiant_connexion = 'walid@maintenance.local' AND c.libelle IN ('logiciel'))
)
WHERE u.role = 'technicien';


INSERT INTO equipements (designation, lieu) VALUES
    ('serveur de fichiers', 'salle des serveurs'),
    ('imprimante', 'salle B'),
    ('projecteur', 'salle A'),
    ('point d''accès wifi', 'bloc C'),
    ('PC de la scolarité', 'administration'),
    ('poste de travail', 'salle C');

COMMIT;