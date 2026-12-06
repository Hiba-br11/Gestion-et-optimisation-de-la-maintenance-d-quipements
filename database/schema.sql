CREATE DATABASE IF NOT EXISTS maintenance_equipements
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE maintenance_equipements;

-- Utilisateurs et rôles (mots de passe stockés hachés avec BCrypt)
CREATE TABLE utilisateurs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nom_complet VARCHAR(120) NOT NULL,
    identifiant_connexion VARCHAR(120) NOT NULL UNIQUE,
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    role ENUM('demandeur', 'technicien', 'responsable_maintenance') NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- Référentiel des compétences (réseau, matériel, logiciel)
CREATE TABLE competences (
    id INT AUTO_INCREMENT PRIMARY KEY,
    libelle ENUM('reseau', 'materiel', 'logiciel') NOT NULL UNIQUE
) ENGINE=InnoDB;

-- Table d'association normalisant la relation plusieurs-à-plusieurs entre techniciens et compétences
CREATE TABLE technicien_competences (
    technicien_id INT NOT NULL,
    competence_id INT NOT NULL,
    PRIMARY KEY (technicien_id, competence_id),
    CONSTRAINT fk_tc_technicien FOREIGN KEY (technicien_id)
        REFERENCES utilisateurs(id) ON DELETE CASCADE,--si on supprime un tchnicien ses liens dans ce tableau n'ont plus raison d'etre
    CONSTRAINT fk_tc_competence FOREIGN KEY (competence_id)
        REFERENCES competences(id) ON DELETE RESTRICT --pour empecher de suprimer une competence tq elle est encore associée a au moins un technicien 
) ENGINE=InnoDB;


CREATE TABLE indisponibilites_techniciens (
    id INT AUTO_INCREMENT PRIMARY KEY,
    technicien_id INT NOT NULL,
    date_indisponibilite DATE NOT NULL,
    motif VARCHAR(150) NOT NULL,
    CONSTRAINT fk_indispo_technicien FOREIGN KEY (technicien_id)
        REFERENCES utilisateurs(id) ON DELETE CASCADE,
    INDEX idx_indispo_tech_date (technicien_id, date_indisponibilite)--accelere la recherche des indisponibilités d'un technicien à une date donnée
) ENGINE=InnoDB;


CREATE TABLE equipements (
    id INT AUTO_INCREMENT PRIMARY KEY,
    designation VARCHAR(150) NOT NULL,
    lieu VARCHAR(150) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;


CREATE TABLE demandes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    code_demande VARCHAR(20) NOT NULL UNIQUE,
    equipement_id INT NOT NULL,
    demandeur_id INT NOT NULL,
    technicien_id INT NULL,
    categorie ENUM('reseau', 'materiel', 'logiciel') NOT NULL,
    priorite ENUM('critique', 'haute', 'normale', 'basse') NOT NULL,
    duree_estimee_h INT NOT NULL,
    statut ENUM('ouverte', 'assignee', 'en_cours', 'terminee', 'annulee')
        NOT NULL DEFAULT 'ouverte',
    date_signalement DATE NOT NULL,
    date_planifiee DATE NULL,
    date_fin DATE NULL,
    CONSTRAINT chk_duree_estimee CHECK (duree_estimee_h BETWEEN 1 AND 8)--duree entre 1 et 8 h,
    CONSTRAINT fk_demande_equipement FOREIGN KEY (equipement_id)
        REFERENCES equipements(id) ON DELETE RESTRICT,
    CONSTRAINT fk_demande_demandeur FOREIGN KEY (demandeur_id)
        REFERENCES utilisateurs(id) ON DELETE RESTRICT,
    CONSTRAINT fk_demande_technicien FOREIGN KEY (technicien_id)
        REFERENCES utilisateurs(id) ON DELETE SET NULL,
    INDEX idx_demandes_statut_date (statut, date_signalement),--on a ajoute index pour accelerer le filtrage par statut et date de signalement
    INDEX idx_demandes_planif (date_planifiee, technicien_id),--pour accelerer la lecture du planning par date et technicien affecté
    INDEX idx_demandes_demandeur (demandeur_id)--accelere la recuperation des demandes d'un demandeur donné
) ENGINE=InnoDB;


CREATE TABLE comptes_rendus (
    id INT AUTO_INCREMENT PRIMARY KEY,
    demande_id INT NOT NULL UNIQUE,
    cause_panne TEXT NOT NULL,
    action_realisee TEXT NOT NULL,
    duree_reelle_h INT NOT NULL,
    CONSTRAINT chk_duree_reelle CHECK (duree_reelle_h > 0),
    CONSTRAINT fk_cr_demande FOREIGN KEY (demande_id)
        REFERENCES demandes(id) ON DELETE CASCADE--si une ligne de demande supprimée  mysql supprime automatiquement le compte_rendu lié
) ENGINE=InnoDB;