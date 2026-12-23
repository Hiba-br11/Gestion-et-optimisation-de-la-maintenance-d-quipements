CREATE DATABASE IF NOT EXISTS maintenance_equipements
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE maintenance_equipements;

-- Techniciens (entité Java à part, liée à utilisateur par technicien_id)
CREATE TABLE technicien (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    prenom VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

-- Utilisateurs et rôles (mots de passe stockés hachés avec BCrypt)
CREATE TABLE utilisateur (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    prenom VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    role ENUM('DEMANDEUR', 'TECHNICIEN', 'RESPONSABLE') NOT NULL,
    technicien_id BIGINT NULL UNIQUE,
    CONSTRAINT fk_utilisateur_technicien FOREIGN KEY (technicien_id)
        REFERENCES technicien(id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- Compétences d'un technicien : stockées directement en texte, pas de table de référence
CREATE TABLE technicien_competence (
    technicien_id BIGINT NOT NULL,
    competence VARCHAR(20) NOT NULL,
    PRIMARY KEY (technicien_id, competence),
    FOREIGN KEY (technicien_id)
        REFERENCES technicien(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE indisponibilite (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    technicien_id BIGINT NOT NULL,
    jour DATE NOT NULL,
    motif VARCHAR(150) NULL,
    CONSTRAINT fk_indispo_technicien FOREIGN KEY (technicien_id)
        REFERENCES technicien(id) ON DELETE CASCADE,
    UNIQUE KEY uk_indispo_tech_jour (technicien_id, jour),
    INDEX idx_indispo_tech_date (technicien_id, jour)      -- accelere la recherche des indisponibilités d'un technicien à une date donnée
) ENGINE=InnoDB;

CREATE TABLE equipement (
    id INT AUTO_INCREMENT PRIMARY KEY,
    designation VARCHAR(150) NOT NULL,
    lieu VARCHAR(150) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE demande (
    id INT AUTO_INCREMENT PRIMARY KEY,
    code_demande VARCHAR(20) NOT NULL UNIQUE,
    equipement_id INT NOT NULL,
    demandeur_id BIGINT NOT NULL,
    technicien_id BIGINT NULL,
    categorie ENUM('reseau', 'materiel', 'logiciel') NOT NULL,
    priorite ENUM('critique', 'haute', 'normale', 'basse') NOT NULL,
    duree_estimee_h INT NOT NULL,
    statut ENUM('ouverte', 'assignee', 'en_cours', 'terminee', 'annulee')
        NOT NULL DEFAULT 'ouverte',
    date_signalement DATE NOT NULL,
    date_planifiee DATE NULL,
    date_fin DATE NULL,
    CONSTRAINT chk_duree_estimee CHECK (duree_estimee_h BETWEEN 1 AND 8),     -- duree entre 1 et 8 h,
    CONSTRAINT fk_demande_equipement FOREIGN KEY (equipement_id)
        REFERENCES equipement(id) ON DELETE RESTRICT,
    CONSTRAINT fk_demande_demandeur FOREIGN KEY (demandeur_id)
        REFERENCES utilisateur(id) ON DELETE RESTRICT,
    CONSTRAINT fk_demande_technicien FOREIGN KEY (technicien_id)
        REFERENCES utilisateur(id) ON DELETE SET NULL,
    INDEX idx_demandes_statut_date (statut, date_signalement),-- on a ajoute index pour accelerer le filtrage par statut et date de signalement
    INDEX idx_demandes_planif (date_planifiee, technicien_id),-- pour accelerer la lecture du planning par date et technicien affecté
    INDEX idx_demandes_demandeur (demandeur_id)         -- accelere la recuperation des demandes d'un demandeur donné
) ENGINE=InnoDB;

CREATE TABLE compte_rendu (
    id INT AUTO_INCREMENT PRIMARY KEY,
    demande_id INT NOT NULL UNIQUE,
    cause_panne TEXT NOT NULL,
    action_realisee TEXT NOT NULL,
    duree_reelle_h INT NOT NULL,
    CONSTRAINT chk_duree_reelle CHECK (duree_reelle_h > 0),
    CONSTRAINT fk_cr_demande FOREIGN KEY (demande_id)
        REFERENCES demande(id) ON DELETE CASCADE                -- si une ligne de demande supprimée  mysql supprime automatiquement le compte_rendu lié
) ENGINE=InnoDB;