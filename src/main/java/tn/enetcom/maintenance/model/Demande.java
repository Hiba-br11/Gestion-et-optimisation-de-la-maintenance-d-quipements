package tn.enetcom.maintenance.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "demande")
@Getter
@Setter
@NoArgsConstructor
public class Demande {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code_demande", nullable = false, unique = true, length = 20)
    private String code;

    @ManyToOne(optional = false)
    @JoinColumn(name = "equipement_id")
    private Equipement equipement;

    @ManyToOne(optional = false)
    @JoinColumn(name = "demandeur_id")
    private Utilisateur demandeur;

    @ManyToOne
    @JoinColumn(name = "technicien_id") // référence utilisateur.id
    private Utilisateur technicien;

    @Convert(converter = Categorie.Conv.class)
    @Column(name = "categorie", nullable = false)
    private Competence categorie;

    @Convert(converter = Priorite.Conv.class)
    @Column(name = "priorite", nullable = false)
    private Priorite priorite;

    @Convert(converter = Statut.Conv.class)
    @Column(name = "statut", nullable = false)
    private Statut statut = Statut.OUVERTE;

    @Column(name = "duree_estimee_h", nullable = false)
    private int dureeEstimee;

    @Column(name = "date_signalement", nullable = false)
    private LocalDate dateSignalement;

    @Column(name = "date_planifiee")
    private LocalDate datePlanifiee;

    @Column(name = "date_fin")
    private LocalDate dateFin;
}
