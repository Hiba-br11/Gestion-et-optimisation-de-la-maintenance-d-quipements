package tn.enetcom.maintenance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.enetcom.maintenance.model.Utilisateur;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    @Query("select u from Utilisateur u where u.email = :email")
    Optional<Utilisateur> findByEmail(@Param("email") String email);

    Optional<Utilisateur> findByTechnicienId(Long technicienId);
}
