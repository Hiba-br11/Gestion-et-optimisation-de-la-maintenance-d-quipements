package optimisation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import optimisation.algo.PlanificationService;
import optimisation.modele.Categorie;
import optimisation.modele.ComparaisonResultat;
import optimisation.modele.Demande;
import optimisation.modele.Planification;
import optimisation.modele.Priorite;
import optimisation.modele.Technicien;

class PlanificationServiceTest {

    private static final LocalDate J16 = LocalDate.of(2026, 11, 16);

    private final Technicien samir = new Technicien(1, "Samir", Set.of(Categorie.RESEAU, Categorie.MATERIEL), Set.of());
    private final Technicien hela  = new Technicien(2, "Hela",  Set.of(Categorie.MATERIEL, Categorie.LOGICIEL), Set.of());
    private final Technicien walid = new Technicien(3, "Walid", Set.of(Categorie.LOGICIEL), Set.of());
    private final List<Technicien> techs = List.of(samir, hela, walid);

    private final List<Demande> ouvertes = List.of(
            new Demande(5, Categorie.MATERIEL, Priorite.BASSE, 4, LocalDate.of(2026, 11, 9)),
            new Demande(6, Categorie.RESEAU, Priorite.CRITIQUE, 6, LocalDate.of(2026, 11, 13)),
            new Demande(7, Categorie.MATERIEL, Priorite.NORMALE, 3, LocalDate.of(2026, 11, 10)),
            new Demande(8, Categorie.LOGICIEL, Priorite.HAUTE, 5, LocalDate.of(2026, 11, 12)),
            new Demande(9, Categorie.RESEAU, Priorite.NORMALE, 4, LocalDate.of(2026, 11, 11)));

    private final PlanificationService service = new PlanificationService();

    @Test
    void proposerSansRechercheLocale() {
        Planification p = service.proposer(J16, ouvertes, techs, Map.of(), false);
        assertEquals(66, p.getValeurTotale());
    }

    @Test
    void proposerAvecRechercheLocale() {
        Planification p = service.proposer(J16, ouvertes, techs, Map.of(), true);
        assertEquals(74, p.getValeurTotale());
    }

    @Test
    void chargeNullAcceptee() {
        Planification p = service.proposer(J16, ouvertes, techs, null, false);
        assertEquals(66, p.getValeurTotale());
    }

    @Test
    void comparerAvecRechercheLocale() {
        ComparaisonResultat c = service.comparer(J16, ouvertes, techs, Map.of(), true);
        assertEquals(74, c.valeurAlgorithme());
        assertEquals(54, c.valeurOrdreArrivee());
        assertEquals(0, c.critiquesNonTraiteesAlgorithme());
        assertEquals(1, c.critiquesNonTraiteesOrdreArrivee());
    }
}