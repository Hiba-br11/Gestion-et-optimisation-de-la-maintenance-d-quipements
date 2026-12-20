package optimisation;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import optimisation.algo.PlanificationService;
import optimisation.modele.Categorie;
import optimisation.modele.ComparaisonResultat;
import optimisation.modele.Demande;
import optimisation.modele.Planification;
import optimisation.modele.Priorite;
import optimisation.modele.Technicien;

public class Main {

    public static void main(String[] args) {
        Technicien samir = new Technicien(1, "Samir", Set.of(Categorie.RESEAU, Categorie.MATERIEL), Set.of());
        Technicien hela  = new Technicien(2, "Hela",  Set.of(Categorie.MATERIEL, Categorie.LOGICIEL), Set.of());
        Technicien walid = new Technicien(3, "Walid", Set.of(Categorie.LOGICIEL), Set.of());
        List<Technicien> techs = List.of(samir, hela, walid);

        PlanificationService service = new PlanificationService();

        // ---------- Scénario 5 : planification du lundi 16 novembre 2026 ----------
        LocalDate j16 = LocalDate.of(2026, 11, 16);
        Demande d2 = new Demande(2, Categorie.RESEAU, Priorite.HAUTE, 3, LocalDate.of(2026, 11, 20));
        Demande d3 = new Demande(3, Categorie.MATERIEL, Priorite.NORMALE, 2, LocalDate.of(2026, 11, 20));
        Demande d5 = new Demande(5, Categorie.MATERIEL, Priorite.BASSE, 4, LocalDate.of(2026, 11, 9));
        Demande d6 = new Demande(6, Categorie.RESEAU, Priorite.CRITIQUE, 6, LocalDate.of(2026, 11, 13));
        Demande d7 = new Demande(7, Categorie.MATERIEL, Priorite.NORMALE, 3, LocalDate.of(2026, 11, 10));
        Demande d8 = new Demande(8, Categorie.LOGICIEL, Priorite.HAUTE, 5, LocalDate.of(2026, 11, 12));
        Demande d9 = new Demande(9, Categorie.RESEAU, Priorite.NORMALE, 4, LocalDate.of(2026, 11, 11));

        List<Demande> ouvertes16 = List.of(d2, d3, d5, d6, d7, d8, d9);

        System.out.println("===== SCENARIO 5 : " + j16 + " =====");
        System.out.println("-- Glouton seul");
        System.out.println(service.proposer(j16, ouvertes16, techs, Map.of(), false));
        System.out.println("-- Glouton + recherche locale");
        System.out.println(service.proposer(j16, ouvertes16, techs, Map.of(), true));
        System.out.println("-- Comparaison avec l'ordre d'arrivée");
        ComparaisonResultat c = service.comparer(j16, ouvertes16, techs, Map.of(), true);
        System.out.println(c);
        System.out.println("Gain de l'algorithme : " + c.gain());

        // ---------- Scénario 7 : D5 devient critique, planification du mardi 17 novembre ----------
        LocalDate j17 = LocalDate.of(2026, 11, 17);
        d5.setPriorite(Priorite.CRITIQUE);
        // D6, D7 et D8 ont été validées le 16 novembre : restent ouvertes D5, D9, D2 et D3
        List<Demande> ouvertes17 = List.of(d2, d3, d5, d9);

        System.out.println();
        System.out.println("===== SCENARIO 7 : " + j17 + " (D5 passée à CRITIQUE) =====");
        Planification p17 = service.proposer(j17, ouvertes17, techs, Map.of(), false);
        System.out.println(p17);
    }
}
