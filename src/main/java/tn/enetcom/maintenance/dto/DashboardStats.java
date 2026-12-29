package tn.enetcom.maintenance.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

/** Statistics returned to the responsible user's dashboard. */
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
}
