package tn.enetcom.maintenance.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.enetcom.maintenance.dto.DashboardStats;
import tn.enetcom.maintenance.model.Demande;
import tn.enetcom.maintenance.model.Statut;
import tn.enetcom.maintenance.repository.StatistiquesRepository;

import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class StatistiquesService {

    private final StatistiquesRepository repository;

    public StatistiquesService(StatistiquesRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public DashboardStats getDashboardStats() {

        DashboardStats stats = new DashboardStats();

        // 1. Statistiques existantes
        stats.setTotalDemandes(repository.count());
        stats.setDemandesOuvertes(repository.countByStatut(Statut.OUVERTE));
        stats.setDemandesAssignees(repository.countByStatut(Statut.ASSIGNEE));
        stats.setDemandesEnCours(repository.countByStatut(Statut.EN_COURS));
        stats.setDemandesTerminees(repository.countByStatut(Statut.TERMINEE));
        stats.setDemandesAnnulees(repository.countByStatut(Statut.ANNULEE));

        stats.setDemandesParStatut(toMap(repository.countByStatut()));
        stats.setDemandesParCategorie(toMap(repository.countByCategorie()));
        stats.setDemandesParPriorite(toMap(repository.countByPriorite()));

        // 2. Nouvelles statistiques
        List<Demande> demandes = repository.findAll();

        Map<String, Long> charge = new LinkedHashMap<>();
        Map<String, Long> pannes = new LinkedHashMap<>();

        List<DashboardStats.DemandeAttente> attente =
                new ArrayList<>();

        long sommeJours = 0;
        long nombreTerminees = 0;
        long nombreAvecPlanning = 0;
        long nombreDansLesDelais = 0;

        for (Demande d : demandes) {

            // 3. Délai moyen de résolution
            if (d.getStatut() == Statut.TERMINEE
                    && d.getDateSignalement() != null
                    && d.getDateFin() != null) {

                long jours = ChronoUnit.DAYS.between(
                        d.getDateSignalement(), d.getDateFin());

                if (jours >= 0) {
                    sommeJours += jours;
                    nombreTerminees++;

                    // 4. Respect du planning
                    if (d.getDatePlanifiee() != null) {
                        nombreAvecPlanning++;

                        if (!d.getDateFin().isAfter(d.getDatePlanifiee())) {
                            nombreDansLesDelais++;
                        }
                    }
                }
            }

            // 5. Charge par technicien
            if (d.getTechnicien() != null
                    && (d.getStatut() == Statut.ASSIGNEE
                    || d.getStatut() == Statut.EN_COURS)) {

                charge.merge(
                        d.getTechnicien().getPrenom(),
                        (long) d.getDureeEstimee(),
                        Long::sum);
            }

            // 6. Équipements les plus souvent en panne
            if (d.getEquipement() != null
                    && d.getStatut() != Statut.ANNULEE) {

                pannes.merge(
                        d.getEquipement().getDesignation(),
                        1L, Long::sum);
            }

            // 7. Détail des demandes en attente
            if (d.getStatut() == Statut.OUVERTE) {

                attente.add(new DashboardStats.DemandeAttente(
                        d.getCode(),
                        d.getEquipement() != null
                                ? d.getEquipement().getDesignation()
                                : "Non renseigné",
                        String.valueOf(d.getPriorite()),
                        String.valueOf(d.getDateSignalement())
                ));
            }
        }

        // 8. Calcul du délai moyen
        if (nombreTerminees > 0) {
            stats.setDelaiMoyenResolution(
                    (double) sommeJours / nombreTerminees);
        }

        // 9. Calcul du taux de respect du planning
        if (nombreAvecPlanning > 0) {
            stats.setTauxRespectDelais(
                    100.0 * nombreDansLesDelais / nombreAvecPlanning);
        }

        // 10. Enregistrement des nouvelles statistiques
        stats.setChargeParTechnicien(charge);
        stats.setPannesParEquipement(pannes);
        stats.setDetailDemandesEnAttente(attente);

        return stats;
    }

    private Map<String, Long> toMap(List<Object[]> rows) {

        Map<String, Long> result = new LinkedHashMap<>();

        for (Object[] row : rows) {
            result.put(String.valueOf(row[0]),
                    ((Number) row[1]).longValue());
        }

        return result;
    }
}