package tn.enetcom.maintenance.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.enetcom.maintenance.dto.DashboardStats;
import tn.enetcom.maintenance.repository.StatistiquesRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatistiquesService {

    private final StatistiquesRepository repository;

    public DashboardStats getDashboardStats() {
        DashboardStats stats = new DashboardStats();

        stats.setTotalDemandes(repository.count());
        stats.setDemandesOuvertes(repository.countByStatut("ouverte"));
        stats.setDemandesAssignees(repository.countByStatut("assignee"));
        stats.setDemandesEnCours(repository.countByStatut("en_cours"));
        stats.setDemandesTerminees(repository.countByStatut("terminee"));
        stats.setDemandesAnnulees(repository.countByStatut("annulee"));

        stats.setDemandesParStatut(toMap(repository.countByStatut()));
        stats.setDemandesParCategorie(toMap(repository.countByCategorie()));
        stats.setDemandesParPriorite(toMap(repository.countByPriorite()));

        return stats;
    }

    private Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] row : rows) {
            result.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }
        return result;
    }
}
