package optimisation.algo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import optimisation.modele.Affectation;
import optimisation.modele.Demande;
import optimisation.modele.Planification;
import optimisation.modele.Technicien;

public final class Glouton {

    private Glouton() { }

    public static Planification planifierGlouton(LocalDate jour, List<Demande> ouvertes,
            List<Technicien> techniciens, Map<Technicien, Integer> chargeDejaAffectee) {

        Comparator<Demande> parScore = Comparator
                .comparingInt((Demande d) -> Score.calculer(d, jour)).reversed()
                .thenComparing(Demande::getDateSignalement)
                .thenComparingInt(Demande::getId);   

        return planifier(jour, ouvertes, techniciens, chargeDejaAffectee, parScore);
    }

    public static Planification planifier(LocalDate jour, List<Demande> ouvertes,
            List<Technicien> techniciens, Map<Technicien, Integer> chargeDejaAffectee,Comparator<Demande> ordre) {

        List<Demande> aTraiter = ouvertes.stream()
                .filter(d -> !d.getDateSignalement().isAfter(jour))
                .sorted(ordre)
                .toList();

        Map<Technicien, Integer> charge = new HashMap<>();
        for (Technicien t : techniciens) {
            charge.put(t, chargeDejaAffectee.getOrDefault(t, 0));
        }

        List<Affectation> affectations = new ArrayList<>();
        List<Demande> nonAffectees = new ArrayList<>();
        int valeur = 0;

        for (Demande d : aTraiter) {
            Technicien choisi = choisirTechnicien(d, jour, techniciens, charge);
            if (choisi == null) {
                nonAffectees.add(d);                       // reste ouverte
            } else {
                affectations.add(new Affectation(d, choisi));
                charge.merge(choisi, d.getDuree(), Integer::sum);
                valeur += Score.calculer(d, jour);
            }
        }
        return new Planification(jour, affectations, nonAffectees, valeur);
    }

    private static Technicien choisirTechnicien(Demande d, LocalDate jour,List<Technicien> techniciens, Map<Technicien, Integer> charge) {
        Technicien meilleur = null;
        for (Technicien t : techniciens) {
            if (!t.aCompetence(d.getCategorie())) continue;                 // compétence manquante
            if (!t.estDisponible(jour)) continue;                           // indisponible ce jour
            if (charge.get(t) + d.getDuree() > Technicien.CAPACITE_JOURNALIERE) continue; // capacité dépassée

            if (meilleur == null || estMeilleur(t, meilleur, charge)) {
                meilleur = t;
            }
        }
        return meilleur;
    }

    private static boolean estMeilleur(Technicien t, Technicien actuel, Map<Technicien, Integer> charge) {
        int c = Integer.compare(charge.get(t), charge.get(actuel));
        if (c != 0) return c < 0;                                           // charge la plus faible
        return t.getPrenom().compareToIgnoreCase(actuel.getPrenom()) < 0;   // égalité : ordre alphabétique
    }
}