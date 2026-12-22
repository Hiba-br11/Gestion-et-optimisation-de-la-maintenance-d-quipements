package tn.enetcom.maintenance.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "compte_rendu")
@Getter
@Setter
@NoArgsConstructor
public class CompteRendu {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "demande_id", nullable = false, unique = true)
    private Long demandeId;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "cause_panne", nullable = false)
    private String cause;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "action_realisee", nullable = false)
    private String action;

    @Column(name = "duree_reelle_h", nullable = false)
    private int dureeReelle;
}
