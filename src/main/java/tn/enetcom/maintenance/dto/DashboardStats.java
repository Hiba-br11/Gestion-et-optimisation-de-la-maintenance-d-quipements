package tn.enetcom.maintenance.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;
import java.util.List;

@Getter
@Setter
public class DashboardStats {

    private long totalDemandes;
    private long demandesOuvertes;
    private long demandesAssignees;
    private long demandesEnCours;
    private long demandesTerminees;
    private long demandesAnnulees;

    private Map<String, Long> demandesParStatut;
    private Map<String, Long> demandesParCategorie;
    private Map<String, Long> demandesParPriorite;

    // Nouvelles statistiques
    private Double delaiMoyenResolution;
    private Double tauxRespectDelais;

    private Map<String, Long> chargeParTechnicien;
    private Map<String, Long> pannesParEquipement;

    private List<DemandeAttente> detailDemandesEnAttente;

    public record DemandeAttente(
        String code,
        String equipement,
        String priorite,
        String dateSignalement
    ) {}
}