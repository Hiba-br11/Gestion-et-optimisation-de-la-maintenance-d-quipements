package tn.enetcom.maintenance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.enetcom.maintenance.model.Demande;
import tn.enetcom.maintenance.model.Statut;


import java.util.List;

public interface StatistiquesRepository extends JpaRepository<Demande, Long> {

    @Query("""
            SELECT d.statut, COUNT(d)
            FROM Demande d
            GROUP BY d.statut
            """)
    List<Object[]> countByStatut();

    @Query("""
            SELECT d.categorie, COUNT(d)
            FROM Demande d
            GROUP BY d.categorie
            """)
    List<Object[]> countByCategorie();

    @Query("""
            SELECT d.priorite, COUNT(d)
            FROM Demande d
            GROUP BY d.priorite
            """)
    List<Object[]> countByPriorite();
    
    @Query("SELECT COUNT(d) FROM Demande d WHERE d.statut = :statut")
    long countByStatut(@Param("statut") Statut statut);
}
