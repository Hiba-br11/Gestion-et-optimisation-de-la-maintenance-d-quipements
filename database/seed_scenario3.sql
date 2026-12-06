

USE maintenance_equipements;

START TRANSACTION;

--d1(materiel) affecte a samir planifié le 2026-11-05
UPDATE demandes d
JOIN utilisateurs u ON u.identifiant_connexion = 'samir@maintenance.local'
SET d.technicien_id = u.id,
    d.statut = 'assignee',
    d.date_planifiee = '2026-11-05'
WHERE d.code_demande = 'D1';

-- d2 (reseau) -> affecte a samir et planifié le 2026-11-05
UPDATE demandes d
JOIN utilisateurs u ON u.identifiant_connexion = 'samir@maintenance.local'
SET d.technicien_id = u.id,
    d.statut = 'assignee',
    d.date_planifiee = '2026-11-05'
WHERE d.code_demande = 'D2';

-- d3 (logiciel) -> affecte a walid et planifié le 2026-11-05
UPDATE demandes d
JOIN utilisateurs u ON u.identifiant_connexion = 'walid@maintenance.local'
SET d.technicien_id = u.id,
    d.statut = 'assignee',
    d.date_planifiee = '2026-11-05'
WHERE d.code_demande = 'D3';

-- d4 (materiel) -> affecte a hela et planifié le 2026-11-06
UPDATE demandes d
JOIN utilisateurs u ON u.identifiant_connexion = 'hela@maintenance.local'
SET d.technicien_id = u.id,
    d.statut = 'assignee',
    d.date_planifiee = '2026-11-06'
WHERE d.code_demande = 'D4';

--d5 (reseau) -> affecte à samir et planifiée le 2026-11-06
UPDATE demandes d
JOIN utilisateurs u ON u.identifiant_connexion = 'samir@maintenance.local'
SET d.technicien_id = u.id,
    d.statut = 'assignee',
    d.date_planifiee = '2026-11-06'
WHERE d.code_demande = 'D5';

COMMIT;