package tn.enetcom.maintenance.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.enetcom.maintenance.model.*;
import tn.enetcom.maintenance.repository.DemandeRepository;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class ConflitService {
    public static final int CAPACITE = 8;

    private final DemandeRepository demandes;
    private final TechnicienService techniciens;

    /** Toutes les heures du technicien ce jour-là, sauf les demandes annulées. */
    public int charge(Long utilisateurId, LocalDate jour) {
        return demandes.findByTechnicienIdAndDatePlanifiee(utilisateurId, jour).stream()
                .filter(d -> d.getStatut() != Statut.ANNULEE)
                .mapToInt(Demande::getDureeEstimee)
                .sum();
    }

    public void verifierAffectation(Demande d, Utilisateur technicien, LocalDate jour) {
        verifierTransition(d, Statut.ASSIGNEE);
        Technicien fiche = technicien.getTechnicien();
        if (technicien.getRole() != Role.TECHNICIEN || fiche == null) {
            throw conflit("Cet utilisateur n'est pas un technicien");
        }
        if (jour.isBefore(d.getDateSignalement())) {
            throw conflit("Le jour planifié est avant la date de signalement");
        }
        if (!fiche.getCompetences().contains(d.getCategorie())) {
            throw conflit("Compétence manquante : " + d.getCategorie().name().toLowerCase() + " requis");
        }
        if (techniciens.estIndisponible(fiche.getId(), jour)) {
            throw conflit("Technicien indisponible le " + jour);
        }
        int charge = charge(technicien.getId(), jour);
        if (charge + d.getDureeEstimee() > CAPACITE) {
            throw conflit("Capacité journalière dépassée : " + charge + " h + " + d.getDureeEstimee()
                    + " h = " + (charge + d.getDureeEstimee()) + " h pour " + CAPACITE + " h");
        }
    }

    public void verifierTransition(Demande d, Statut suivant) {
        if (!d.getStatut().peutPasserA(suivant)) {
            throw conflit("Changement de statut non autorisé : " + d.getStatut().name().toLowerCase()
                    + " vers " + suivant.name().toLowerCase());
        }
    }

    public void verifierProprietaire(Demande d, Utilisateur technicien) {
        if (d.getTechnicien() == null || !d.getTechnicien().getId().equals(technicien.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette intervention ne vous est pas affectée");
        }
    }

    public void verifierCompteRendu(String cause, String action, Integer dureeReelle) {
        if (cause == null || cause.isBlank() || action == null || action.isBlank()
                || dureeReelle == null || dureeReelle <= 0) {
            throw conflit("Compte rendu manquant : cause, action et durée réelle sont obligatoires");
        }
    }

    private ResponseStatusException conflit(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
