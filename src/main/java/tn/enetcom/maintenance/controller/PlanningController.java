package tn.enetcom.maintenance.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import tn.enetcom.maintenance.model.Demande;
import tn.enetcom.maintenance.service.MailService;
import tn.enetcom.maintenance.service.PlanningService;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/planning")
@RequiredArgsConstructor
public class PlanningController {
    public record Affectation(Long demandeId, Long technicienId, LocalDate jour) {}

    private final PlanningService service;
    private final MailService mails;

    @GetMapping
    public List<PlanningService.Ligne> planning(
            @RequestParam("debut") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam(name = "nbJours", defaultValue = "7") int nbJours,
            Principal p) {
        return service.planning(debut, nbJours, p.getName());
    }

    // POST réservé au RESPONSABLE par SecurityConfig
    @PostMapping("/affectations")
    public DemandeController.Reponse affecter(@RequestBody Affectation a) {
        Demande d = service.affecter(a.demandeId(), a.technicienId(), a.jour());
        mails.interventionAffectee(d);
        return DemandeController.Reponse.de(d);
    }
}
