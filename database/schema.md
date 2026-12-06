# Modèle relationnel — Base de données (Eya)

Ce diagramme représente les tables et relations de la base de données pour la gestion et l'optimisation de la maintenance d'équipements, conformément au cahier des charges (`sujet2`) et à la répartition des tâches de l'équipe.

```mermaid
erDiagram
    utilisateurs {
        int id PK
        varchar nom_complet
        varchar identifiant_connexion UK
        varchar mot_de_passe_hash
        enum role "demandeur | technicien | responsable_maintenance"
    }

    competences {
        int id PK
        enum libelle UK "reseau | materiel | logiciel"
    }

    technicien_competences {
        int technicien_id PK,FK
        int competence_id PK,FK
    }

    indisponibilites_techniciens {
        int id PK
        int technicien_id FK
        date date_indisponibilite
        varchar motif
    }

    equipements {
        int id PK
        varchar designation
        varchar lieu
    }

    demandes {
        int id PK
        varchar code_demande UK
        int equipement_id FK
        int demandeur_id FK
        int technicien_id FK
        enum categorie "reseau | materiel | logiciel"
        enum priorite "critique | haute | normale | basse"
        int duree_estimee_h "1..8"
        enum statut "ouverte | assignee | en_cours | terminee | annulee"
        date date_signalement
        date date_planifiee
        date date_fin
    }

    comptes_rendus {
        int id PK
        int demande_id FK,UK
        text cause_panne
        text action_realisee
        int duree_reelle_h
    }

    utilisateurs ||--o{ indisponibilites_techniciens : "declare"
    utilisateurs ||--o{ technicien_competences : "maitrise"
    competences ||--o{ technicien_competences : "correspond_a"
    utilisateurs ||--o{ demandes : "signale"
    utilisateurs ||--o{ demandes : "est_affecte_a"
    equipements ||--o{ demandes : "subit"
    demandes ||--o| comptes_rendus : "exige_pour_cloture"