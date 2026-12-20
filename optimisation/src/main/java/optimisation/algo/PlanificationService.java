package optimisation.algo;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import optimisation.modele.ComparaisonResultat;
import optimisation.modele.Demande;
import optimisation.modele.Planification;
import optimisation.modele.Technicien;

public class PlanificationService {

    public Planification proposer(LocalDate jour, List<Demande> ouvertes, List<Technicien> techniciens,
            Map<Technicien, Integer> chargeExistante, boolean avecRechercheLocale) {

        Map<Technicien, Integer> charge = (chargeExistante == null) ? Map.of() : chargeExistante;
        Planification glouton = Glouton.planifierGlouton(jour, ouvertes, techniciens, charge);
        return avecRechercheLocale ? RechercheLocale.ameliorer(glouton, techniciens, charge): glouton;
    }

   
    public ComparaisonResultat comparer(LocalDate jour, List<Demande> ouvertes, List<Technicien> techniciens,
            Map<Technicien, Integer> chargeExistante, boolean avecRechercheLocale) {

        Map<Technicien, Integer> charge = (chargeExistante == null) ? Map.of() : chargeExistante;

        Planification algorithme = proposer(jour, ouvertes, techniciens, charge, avecRechercheLocale);
        Planification arrivee = Comparaison.planifierOrdreArrivee(jour, ouvertes, techniciens, charge);
        return new ComparaisonResultat(algorithme, arrivee);
    }
}
