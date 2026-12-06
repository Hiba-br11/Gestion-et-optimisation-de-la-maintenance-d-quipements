

USE maintenance_equipements;

START TRANSACTION;

--scenario5
UPDATE demandes
SET statut = 'en_cours'
WHERE code_demande IN ('D1', 'D3');

--scenario6
INSERT INTO comptes_rendus (demande_id, cause_panne, action_realisee, duree_reelle_h)
SELECT
    d.id,
    'Câble HDMI défectueux et filtre à poussière encrassé sur le projecteur de la salle A.',
    'Remplacement du câble HDMI, nettoyage complet du filtre et test d''affichage validé.',
    2
FROM demandes d
WHERE d.code_demande = 'D1'
LIMIT 1;

INSERT INTO comptes_rendus (demande_id, cause_panne, action_realisee, duree_reelle_h)
SELECT
    d.id,
    'Version obsolète du client de gestion de la scolarité provoquant un blocage au démarrage.',
    'Mise à jour vers la version stable, vérification de la connexion et test de lancement.',
    2
FROM demandes d
WHERE d.code_demande = 'D3'
LIMIT 1;

--scenario7
UPDATE demandes
SET statut = 'terminee',
    date_fin = '2026-11-05'
WHERE code_demande IN ('D1', 'D3');

-- annulation de d6
UPDATE demandes
SET statut = 'annulee'
WHERE code_demande = 'D6';

COMMIT;