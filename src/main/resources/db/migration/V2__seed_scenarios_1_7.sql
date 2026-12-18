USE maintenance_equipements;

START TRANSACTION;

INSERT INTO technicien (id, prenom) VALUES
    (2, 'Samir'),
    (3, 'Hela'),
    (4, 'Walid');

INSERT INTO utilisateur (id, nom_complet, identifiant_connexion, mot_de_passe_hash, role, technicien_id) VALUES
    (1, 'Mehdi', 'mehdi@maintenance.local', '$2y$10$d45irCiz7yEY9k2oLGNbD.vXC7TKVne63hMrgyZqt42Ny5DQl.nUm', 'responsable_maintenance', NULL),
    (2, 'Samir', 'samir@maintenance.local', '$2y$10$VckEAiAvoGYEdm.lAhIv5eb6Mta3DRrxo8QqR3PU065iXuEl8MRrS', 'technicien', 2),
    (3, 'Hela', 'hela@maintenance.local', '$2y$10$sE6Q4FpBw2DKf2JhY4p7seHteYqv9ngtgP2J2NfEn/JiQS1PtHYRi', 'technicien', 3),
    (4, 'Walid', 'walid@maintenance.local', '$2y$10$jEq92kI0NAulqa47E4Wyv.nZCA7R/RxumouwPriB5yx6U4FzJwKta', 'technicien', 4),
    (5, 'Rania', 'rania@maintenance.local', '$2y$10$NLUJlCm2K/qpfjSDjh4qU.bmrgA7e4FAP9C.605EP9A1RYo/6byva', 'demandeur', NULL),
    (6, 'Anis', 'anis@maintenance.local', '$2y$10$bYxx5EtaeF/00/tlbvWC0.UQK7TjdDwEyo1ewaaJnGDiIvQrXLejq', 'demandeur', NULL),
    (7, 'Sarra', 'sarra@maintenance.local', '$2y$10$YsN6wRVto013SnSZSrkAPOTTO8ktUFxty/wyvQC8nY8QFrLRN2o4m', 'demandeur', NULL);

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
