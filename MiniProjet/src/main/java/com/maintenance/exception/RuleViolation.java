package com.maintenance.exception;

public enum RuleViolation {

    // ----- your rules (requests) -----
    DUREE_INVALIDE(422, "La durée estimée doit être comprise entre 1 et 8 heures."),
    DATE_INVALIDE(422, "La date saisie est invalide."),
    DONNEES_MANQUANTES(422, "Des champs obligatoires sont manquants."),
    TRANSITION_INTERDITE(409, "Changement de statut non autorisé."),
    COMPTE_RENDU_MANQUANT(422, "Un compte rendu complet est obligatoire pour terminer l'intervention."),
    DEMANDE_NON_AFFECTEE_A_VOUS(403, "Cette demande n'est pas affectée à ce technicien."),
    ANNULATION_REFUSEE(403, "Vous n'avez pas le droit d'annuler cette demande dans son état actuel."),
    MODIFICATION_REFUSEE(403, "Vous n'avez pas le droit de modifier cette demande."),
    ACCES_REFUSE(403, "Accès refusé."),
    DEMANDE_INTROUVABLE(404, "Demande introuvable."),
    CONFLIT_CONCURRENT(409, "La demande a été modifiée entre-temps, veuillez recharger."),

    // ----- conflict rules (Mohamed's part, shared here) -----
    COMPETENCE_MANQUANTE(409, "Le technicien n'a pas la compétence requise pour cette catégorie."),
    TECHNICIEN_INDISPONIBLE(409, "Le technicien est indisponible ce jour-là."),
    CAPACITE_DEPASSEE(409, "La capacité journalière de 8 heures serait dépassée.");

    private final int httpStatus;
    private final String message;

    RuleViolation(int httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getHttpStatus() { return httpStatus; }
    public String getMessage() { return message; }
}