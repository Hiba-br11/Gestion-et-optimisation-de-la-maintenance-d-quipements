package tn.enetcom.maintenance.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.enetcom.maintenance.model.*;
import tn.enetcom.maintenance.repository.*;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class PlanningService {
    public record Intervention(Long id, String code, String equipement, String lieu,
                               int duree, Priorite priorite, Statut statut) {}
    public record Jour(LocalDate date, boolean indisponible, int charge, List<Intervention> interventions) {}
    public record Ligne(Long technicienId, String prenom, List<Jour> jours) {}

    private final DemandeRepository demandes;
    private final UtilisateurRepository utilisateurs;
    private final TechnicienService techniciens;
    private final ConflitService conflits;
    private final DemandeService demandeService;

    /** Responsable : tous les techniciens. Technicien : seulement lui. */
    public List<Ligne> planning(LocalDate debut, int nbJours, String email) {
        Utilisateur u = demandeService.connecte(email);
        if (u.getRole() == Role.DEMANDEUR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
        if (nbJours < 1 || nbJours > 31) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "nbJours doit être entre 1 et 31");
        }
        return utilisateurs.findAll().stream()
                .filter(t -> t.getRole() == Role.TECHNICIEN && t.getTechnicien() != null)
                .filter(t -> u.getRole() == Role.RESPONSABLE || t.getId().equals(u.getId()))
                .map(t -> new Ligne(t.getId(), t.getTechnicien().getPrenom(),
                        debut.datesUntil(debut.plusDays(nbJours)).map(j -> jour(t, j)).toList()))
                .toList();
    }

    private Jour jour(Utilisateur t, LocalDate date) {
        List<Intervention> liste = demandes.findByTechnicienIdAndDatePlanifiee(t.getId(), date).stream()
                .filter(d -> d.getStatut() != Statut.ANNULEE)
                .map(d -> new Intervention(d.getId(), d.getCode(), d.getEquipement().getDesignation(),
                        d.getEquipement().getLieu(), d.getDureeEstimee(), d.getPriorite(), d.getStatut()))
                .toList();
        return new Jour(date, techniciens.estIndisponible(t.getTechnicien().getId(), date),
                liste.stream().mapToInt(Intervention::duree).sum(), liste);
    }

    /** Affectation manuelle par le responsable. */
    public Demande affecter(Long demandeId, Long technicienId, LocalDate jour) {
        if (demandeId == null || technicienId == null || jour == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "demandeId, technicienId et jour obligatoires");
        }
        Demande d = demandeService.trouver(demandeId);
        Utilisateur t = utilisateurs.findById(technicienId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Technicien introuvable"));
        conflits.verifierAffectation(d, t, jour);
        d.setTechnicien(t);
        d.setDatePlanifiee(jour);
        d.setStatut(Statut.ASSIGNEE);
        return d;
    }
}
