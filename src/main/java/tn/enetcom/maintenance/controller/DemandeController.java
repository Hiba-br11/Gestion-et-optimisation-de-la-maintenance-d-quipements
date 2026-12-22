package tn.enetcom.maintenance.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.enetcom.maintenance.model.*;
import tn.enetcom.maintenance.service.DemandeService;
import tn.enetcom.maintenance.service.MailService;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/demandes")
@RequiredArgsConstructor
public class DemandeController {
    public record Nouvelle(Long equipementId, Competence categorie, Priorite priorite,
                           Integer dureeEstimee, LocalDate dateSignalement) {}
    public record Rapport(String cause, String action, Integer dureeReelle, LocalDate dateFin) {}
    // Réponse sans les objets Utilisateur (sinon le hash du mot de passe sortirait)
    public record Reponse(Long id, String code, String equipement, Competence categorie, Priorite priorite,
                          Statut statut, int dureeEstimee, LocalDate dateSignalement,
                          LocalDate datePlanifiee, LocalDate dateFin) {
        static Reponse de(Demande d) {
            return new Reponse(d.getId(), d.getCode(), d.getEquipement().getDesignation(), d.getCategorie(),
                    d.getPriorite(), d.getStatut(), d.getDureeEstimee(), d.getDateSignalement(),
                    d.getDatePlanifiee(), d.getDateFin());
        }
    }

    private final DemandeService service;
    private final MailService mails;

    @GetMapping
    public List<Reponse> lister(Principal p) {
        return service.lister(p.getName()).stream().map(Reponse::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reponse creer(@RequestBody Nouvelle n, Principal p) {
        Demande d = service.creer(n.equipementId(), n.categorie(), n.priorite(),
                n.dureeEstimee(), n.dateSignalement(), p.getName());
        mails.demandeRecue(d); // après l'enregistrement
        return Reponse.de(d);
    }

    @PostMapping("/{id}/demarrer")
    public Reponse demarrer(@PathVariable Long id, Principal p) {
        return Reponse.de(service.demarrer(id, p.getName()));
    }

    @PostMapping("/{id}/terminer")
    public Reponse terminer(@PathVariable Long id, @RequestBody Rapport r, Principal p) {
        Demande d = service.terminer(id, r.cause(), r.action(), r.dureeReelle(), r.dateFin(), p.getName());
        mails.interventionTerminee(d);
        return Reponse.de(d);
    }

    @PostMapping("/{id}/annuler")
    public Reponse annuler(@PathVariable Long id, Principal p) {
        return Reponse.de(service.annuler(id, p.getName()));
    }
}
