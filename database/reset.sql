USE maintenance_equipements;

SET FOREIGN_KEY_CHECKS = 0;--on desactive temporairement les fk afin d'eviter que truncate soit bloquée par l'ordre de relation entre les tables

TRUNCATE TABLE comptes_rendus;
TRUNCATE TABLE demandes;
TRUNCATE TABLE indisponibilites_techniciens;
TRUNCATE TABLE technicien_competences;
TRUNCATE TABLE equipements;
TRUNCATE TABLE competences;
TRUNCATE TABLE utilisateurs;

SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO competences (libelle) VALUES
    ('reseau'),
    ('materiel'),
    ('logiciel');--on reinsere uniquement competences car cest le tableau referentiel 
/*
*ce fichier sert a remettre bd a etat propre et vide entre 2 series de tests
*truncate table efface les lignes de tests et remets les compteurs a 0*/