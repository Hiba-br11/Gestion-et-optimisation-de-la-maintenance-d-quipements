package tn.enetcom.maintenance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.enetcom.maintenance.model.Demande;

import java.time.LocalDate;
import java.util.List;

public interface DemandeRepository extends JpaRepository<Demande, Long> {
    List<Demande> findByDemandeurId(Long demandeurId);
    List<Demande> findByTechnicienId(Long technicienId);
    List<Demande> findByTechnicienIdAndDatePlanifiee(Long technicienId, LocalDate jour);
}
