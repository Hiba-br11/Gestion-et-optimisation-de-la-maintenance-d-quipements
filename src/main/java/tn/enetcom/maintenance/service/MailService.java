package tn.enetcom.maintenance.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import tn.enetcom.maintenance.model.Demande;
import tn.enetcom.maintenance.model.Role;
import tn.enetcom.maintenance.repository.UtilisateurRepository;

@Service
@RequiredArgsConstructor
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final UtilisateurRepository utilisateurs;

    public void demandeRecue(Demande d) {
        utilisateurs.findAll().stream()
                .filter(u -> u.getRole() == Role.RESPONSABLE)
                .forEach(u -> envoyer(u.getEmail(), "Nouvelle demande " + d.getCode(), resume(d)));
    }

    public void interventionAffectee(Demande d) {
        envoyer(d.getTechnicien().getEmail(), "Intervention affectée " + d.getCode(),
                resume(d) + "\nJour : " + d.getDatePlanifiee());
    }

    public void interventionTerminee(Demande d) {
        envoyer(d.getDemandeur().getEmail(), "Intervention terminée " + d.getCode(),
                resume(d) + "\nDate de fin : " + d.getDateFin());
    }

    private String resume(Demande d) {
        return "Équipement : " + d.getEquipement().getDesignation() + " (" + d.getEquipement().getLieu() + ")"
                + "\nPriorité : " + d.getPriorite().name().toLowerCase();
    }

    // Un problème de mail ne doit jamais annuler l'action déjà enregistrée
    private void envoyer(String destinataire, String sujet, String texte) {
        JavaMailSender mail = sender.getIfAvailable();
        if (mail == null) {
            log.warn("Mail non configuré : {} -> {}", sujet, destinataire);
            return;
        }
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom("maintenance@maintenance.local");
        m.setTo(destinataire);
        m.setSubject(sujet);
        m.setText(texte);
        try {
            mail.send(m);
        } catch (MailException e) {
            log.error("Échec d'envoi à {} : {}", destinataire, e.getMessage());
        }
    }
}
