USE maintenance_equipements;

SET FOREIGN_KEY_CHECKS = 0; -- on desactive temporairement les fk afin d'eviter que truncate soit bloquée par l'ordre de relation entre les tables

TRUNCATE TABLE compte_rendu;
TRUNCATE TABLE demande;
TRUNCATE TABLE indisponibilite;
TRUNCATE TABLE technicien_competence;
TRUNCATE TABLE equipement;
TRUNCATE TABLE utilisateur;
TRUNCATE TABLE technicien;

SET FOREIGN_KEY_CHECKS = 1;
/*
*ce fichier sert a remettre bd a etat propre et vide entre 2 series de tests
*truncate table efface les lignes de tests et remets les compteurs a 0*/