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
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class DemandeService {
    private final DemandeRepository demandes;
    private final CompteRenduRepository comptesRendus;
    private final UtilisateurRepository utilisateurs;
    private final EquipementService equipements;
    private final ConflitService conflits;

    public Utilisateur connecte(String email) {
        return utilisateurs.findByEmail(email).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur inconnu"));
    }

    /** Chacun ne voit que ce qui le concerne. */
    public List<Demande> lister(String email) {
        Utilisateur u = connecte(email);
        return switch (u.getRole()) {
            case RESPONSABLE -> demandes.findAll();
            case TECHNICIEN -> demandes.findByTechnicienId(u.getId());
            case DEMANDEUR -> demandes.findByDemandeurId(u.getId());
        };
    }

    public Demande creer(Long equipementId, Competence categorie, Priorite priorite,
                         Integer duree, LocalDate date, String email) {
        Utilisateur u = connecte(email);
        if (u.getRole() == Role.TECHNICIEN) {
            throw refus("Un technicien ne peut pas signaler de demande");
        }
        if (equipementId == null || categorie == null || priorite == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Champs obligatoires manquants");
        }
        if (duree == null || duree < 1 || duree > 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La durée doit être entre 1 et 8 h");
        }
        Demande d = new Demande();
        d.setEquipement(equipements.trouver(equipementId));
        d.setDemandeur(u);
        d.setCategorie(categorie);
        d.setPriorite(priorite);
        d.setDureeEstimee(duree);
        d.setDateSignalement(date != null ? date : LocalDate.now());
        d.setCode("T" + UUID.randomUUID().toString().substring(0, 12)); // provisoire
        demandes.save(d);
        d.setCode("D" + d.getId());
        return d;
    }

    public Demande demarrer(Long id, String email) {
        Utilisateur u = technicienConnecte(email);
        Demande d = trouver(id);
        conflits.verifierTransition(d, Statut.EN_COURS);
        conflits.verifierProprietaire(d, u);
        d.setStatut(Statut.EN_COURS);
        return d;
    }

    public Demande terminer(Long id, String cause, String action, Integer dureeReelle,
                            LocalDate dateFin, String email) {
        Utilisateur u = technicienConnecte(email);
        Demande d = trouver(id);
        conflits.verifierTransition(d, Statut.TERMINEE);
        conflits.verifierProprietaire(d, u);
        conflits.verifierCompteRendu(cause, action, dureeReelle);
        LocalDate fin = dateFin != null ? dateFin : LocalDate.now();
        if (fin.isBefore(d.getDateSignalement())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date de fin invalide");
        }
        CompteRendu cr = new CompteRendu();
        cr.setDemandeId(d.getId());
        cr.setCause(cause.trim());
        cr.setAction(action.trim());
        cr.setDureeReelle(dureeReelle);
        comptesRendus.save(cr);
        d.setStatut(Statut.TERMINEE);
        d.setDateFin(fin);
        return d;
    }

    public Demande annuler(Long id, String email) {
        Utilisateur u = connecte(email);
        Demande d = trouver(id);
        if (u.getRole() == Role.TECHNICIEN) {
            throw refus("Un technicien ne peut pas annuler une demande");
        }
        if (u.getRole() == Role.DEMANDEUR) {
            if (!d.getDemandeur().getId().equals(u.getId())) {
                throw refus("Ce n'est pas votre demande");
            }
            if (d.getStatut() != Statut.OUVERTE && d.getStatut() != Statut.ASSIGNEE) {
                throw refus("Seul le responsable peut annuler cette demande");
            }
        }
        conflits.verifierTransition(d, Statut.ANNULEE);
        d.setStatut(Statut.ANNULEE);
        return d;
    }

    public Demande trouver(Long id) {
        return demandes.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
    }

    private Utilisateur technicienConnecte(String email) {
        Utilisateur u = connecte(email);
        if (u.getRole() != Role.TECHNICIEN) {
            throw refus("Action réservée au technicien");
        }
        return u;
    }

    private ResponseStatusException refus(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }
}
