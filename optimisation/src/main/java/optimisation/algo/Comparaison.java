package optimisation.algo;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import optimisation.modele.ComparaisonResultat;
import optimisation.modele.Demande;
import optimisation.modele.Planification;
import optimisation.modele.Technicien;

public final class Comparaison {

    private Comparaison() { }
    public static Planification planifierOrdreArrivee(LocalDate jour, List<Demande> ouvertes,
            List<Technicien> techniciens, Map<Technicien, Integer> chargeDejaAffectee) {

        Comparator<Demande> parArrivee = Comparator
                .comparing(Demande::getDateSignalement)
                .thenComparingInt(Demande::getId);  

        return Glouton.planifier(jour, ouvertes, techniciens, chargeDejaAffectee, parArrivee);
    }

    public static ComparaisonResultat comparer(LocalDate jour, List<Demande> ouvertes,
            List<Technicien> techniciens, Map<Technicien, Integer> chargeDejaAffectee) {

        Planification glouton = Glouton.planifierGlouton(jour, ouvertes, techniciens, chargeDejaAffectee);
        Planification arrivee = planifierOrdreArrivee(jour, ouvertes, techniciens, chargeDejaAffectee);
        return new ComparaisonResultat(glouton, arrivee);
    }
}