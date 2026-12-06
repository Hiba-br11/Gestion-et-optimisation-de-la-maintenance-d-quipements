USE maintenance_equipements;
START TRANSACTION;--garantie une insertion atomique

-- S'assurer que les 3 compétences existent (utile si le script est lancé seul)
INSERT IGNORE INTO competences (libelle) VALUES
    ('reseau'),
    ('materiel'),
    ('logiciel');

INSERT INTO utilisateurs (nom_complet, identifiant_connexion, mot_de_passe_hash, role) VALUES
    ('Mehdi', 'mehdi@maintenance.local', '$2y$10$d45irCiz7yEY9k2oLGNbD.vXC7TKVne63hMrgyZqt42Ny5DQl.nUm', 'responsable_maintenance'),
    ('Samir', 'samir@maintenance.local', '$2y$10$VckEAiAvoGYEdm.lAhIv5eb6Mta3DRrxo8QqR3PU065iXuEl8MRrS', 'technicien'),
    ('Hela',  'hela@maintenance.local',  '$2y$10$sE6Q4FpBw2DKf2JhY4p7seHteYqv9ngtgP2J2NfEn/JiQS1PtHYRi',  'technicien'),
    ('Walid', 'walid@maintenance.local', '$2y$10$jEq92kI0NAulqa47E4Wyv.nZCA7R/RxumouwPriB5yx6U4FzJwKta', 'technicien'),
    ('Rania', 'rania@maintenance.local', '$2y$10$NLUJlCm2K/qpfjSDjh4qU.bmrgA7e4FAP9C.605EP9A1RYo/6byva', 'demandeur'),
    ('Anis',  'anis@maintenance.local',  '$2y$10$bYxx5EtaeF/00/tlbvWC0.UQK7TjdDwEyo1ewaaJnGDiIvQrXLejq',  'demandeur'),
    ('Sarra', 'sarra@maintenance.local', '$2y$10$YsN6wRVto013SnSZSrkAPOTTO8ktUFxty/wyvQC8nY8QFrLRN2o4m', 'demandeur');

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