CREATE DATABASE IF NOT EXISTS maintenance_equipements
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE maintenance_equipements;

CREATE TABLE technicien (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    prenom VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE utilisateur (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nom_complet VARCHAR(255) NOT NULL,
    identifiant_connexion VARCHAR(255) NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    role VARCHAR(255) NOT NULL,
    technicien_id BIGINT NULL,
    CONSTRAINT chk_utilisateur_role CHECK (role IN ('demandeur', 'technicien', 'responsable_maintenance')),
    CONSTRAINT fk_utilisateur_technicien FOREIGN KEY (technicien_id)
        REFERENCES technicien(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE technicien_competence (
    technicien_id BIGINT NOT NULL,
    competence VARCHAR(255) NOT NULL,
    PRIMARY KEY (technicien_id, competence),
    CONSTRAINT fk_tc_technicien FOREIGN KEY (technicien_id)
        REFERENCES technicien(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE indisponibilite (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    jour DATE NOT NULL,
    motif VARCHAR(255) NULL,
    technicien_id BIGINT NOT NULL,
    CONSTRAINT uq_indisponibilite_technicien_jour UNIQUE (technicien_id, jour),
    CONSTRAINT fk_indisponibilite_technicien FOREIGN KEY (technicien_id)
        REFERENCES technicien(id) ON DELETE CASCADE,
    INDEX idx_indisponibilite_technicien_jour (technicien_id, jour)
) ENGINE=InnoDB;

CREATE TABLE equipement (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    designation VARCHAR(255) NOT NULL,
    lieu VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE demande (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code_demande VARCHAR(20) NOT NULL UNIQUE,
    equipement_id BIGINT NOT NULL,
    demandeur_id BIGINT NOT NULL,
    technicien_id BIGINT NULL,
    categorie VARCHAR(255) NOT NULL,
    priorite VARCHAR(255) NOT NULL,
    duree_estimee_h INT NOT NULL,
    statut VARCHAR(255) NOT NULL DEFAULT 'ouverte',
    date_signalement DATE NOT NULL,
    date_planifiee DATE NULL,
    date_fin DATE NULL,
    CONSTRAINT chk_demande_duree CHECK (duree_estimee_h BETWEEN 1 AND 8),
    CONSTRAINT chk_demande_categorie CHECK (categorie IN ('reseau', 'materiel', 'logiciel')),
    CONSTRAINT chk_demande_priorite CHECK (priorite IN ('critique', 'haute', 'normale', 'basse')),
    CONSTRAINT chk_demande_statut CHECK (statut IN ('ouverte', 'assignee', 'en_cours', 'terminee', 'annulee')),
    CONSTRAINT fk_demande_equipement FOREIGN KEY (equipement_id)
        REFERENCES equipement(id) ON DELETE RESTRICT,
    CONSTRAINT fk_demande_demandeur FOREIGN KEY (demandeur_id)
        REFERENCES utilisateur(id) ON DELETE RESTRICT,
    CONSTRAINT fk_demande_technicien FOREIGN KEY (technicien_id)
        REFERENCES utilisateur(id) ON DELETE SET NULL,
    INDEX idx_demandes_statut_date (statut, date_signalement),
    INDEX idx_demandes_planif (date_planifiee, technicien_id),
    INDEX idx_demandes_demandeur (demandeur_id)
) ENGINE=InnoDB;

CREATE TABLE compte_rendu (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    demande_id BIGINT NOT NULL UNIQUE,
    cause_panne TEXT NOT NULL,
    action_realisee TEXT NOT NULL,
    duree_reelle_h INT NOT NULL,
    CONSTRAINT chk_compte_rendu_duree CHECK (duree_reelle_h > 0),
    CONSTRAINT fk_compte_rendu_demande FOREIGN KEY (demande_id)
        REFERENCES demande(id) ON DELETE CASCADE
) ENGINE=InnoDB;
