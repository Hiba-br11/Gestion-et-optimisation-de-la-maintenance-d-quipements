package optimisation.algo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import optimisation.modele.Affectation;
import optimisation.modele.Demande;
import optimisation.modele.Planification;
import optimisation.modele.Technicien;

public final class RechercheLocale {

    private RechercheLocale() { }

    public static Planification ameliorer(Planification initiale, List<Technicien> techniciens,Map<Technicien, Integer> chargeDejaAffectee) {
    	Etat courant = Etat.depuis(initiale, techniciens, chargeDejaAffectee);
        courant.insererLibres();         
        boolean ameliore = true;
        while (ameliore) {
            ameliore = false;
            Etat meilleur = null;
            int meilleureValeur = courant.valeur();
            for (Etat voisin : courant.voisins()) {    
                voisin.insererLibres();                
                if (voisin.valeur() > meilleureValeur) {
                    meilleur = voisin;
                    meilleureValeur = voisin.valeur();
                }
            }
            if (meilleur != null) {
                courant = meilleur;
                ameliore = true;
            }
        }
        return courant.versPlanification();
    }
    private static final class Etat {
        private final LocalDate jour;
        private final List<Technicien> techniciens;
        private final Map<Technicien, Integer> base;          
        private final Map<Demande, Technicien> affectees;
        private final List<Demande> libres;
        private Etat(LocalDate jour, List<Technicien> techniciens, Map<Technicien, Integer> base,Map<Demande, Technicien> affectees, List<Demande> libres) {
            this.jour = jour;
            this.techniciens = techniciens;
            this.base = base;
            this.affectees = affectees;
            this.libres = libres;
        }

        static Etat depuis(Planification p, List<Technicien> techniciens, Map<Technicien, Integer> base) {
            Map<Demande, Technicien> aff = new LinkedHashMap<>();
            for (Affectation a : p.getAffectations()) {
                aff.put(a.demande(), a.technicien());
            }
            return new Etat(p.getJour(), techniciens, base, aff, new ArrayList<>(p.getNonAffectees()));
        }

        Etat copie() {
            return new Etat(jour, techniciens, base,
                    new LinkedHashMap<>(affectees), new ArrayList<>(libres));
        }

        int valeur() {
            return affectees.keySet().stream().mapToInt(d -> Score.calculer(d, jour)).sum();
        }

        Map<Technicien, Integer> charges() {
            Map<Technicien, Integer> c = new HashMap<>();
            for (Technicien t : techniciens) {
                c.put(t, base.getOrDefault(t, 0));
            }
            affectees.forEach((d, t) -> c.merge(t, d.getDuree(), Integer::sum));
            return c;
        }

        void insererLibres() {
            libres.sort(Comparator
                    .comparingInt((Demande d) -> Score.calculer(d, jour)).reversed()
                    .thenComparing(Demande::getDateSignalement)
                    .thenComparingInt(Demande::getId));

            Map<Technicien, Integer> charge = charges();
            Iterator<Demande> it = libres.iterator();
            while (it.hasNext()) {
                Demande d = it.next();
                Technicien t = Glouton.choisirTechnicien(d, jour, techniciens, charge);
                if (t != null) {
                    affectees.put(d, t);
                    charge.merge(t, d.getDuree(), Integer::sum);
                    it.remove();
                }
            }
        }

        List<Etat> voisins() {
            List<Etat> resultat = new ArrayList<>();
            Map<Technicien, Integer> charge = charges();
            List<Map.Entry<Demande, Technicien>> liste = new ArrayList<>(affectees.entrySet());

            for (Map.Entry<Demande, Technicien> e : liste) {
                Demande d = e.getKey();
                Technicien source = e.getValue();
                for (Technicien cible : techniciens) {
                    if (cible.equals(source)) continue;
                    if (peutPrendre(cible, d, charge.get(cible))) {
                        Etat v = copie();
                        v.affectees.put(d, cible);
                        resultat.add(v);
                    }
                }
            }

            for (int i = 0; i < liste.size(); i++) {
                for (int j = i + 1; j < liste.size(); j++) {
                    Demande d1 = liste.get(i).getKey();
                    Technicien a = liste.get(i).getValue();
                    Demande d2 = liste.get(j).getKey();
                    Technicien b = liste.get(j).getValue();
                    if (a.equals(b)) continue;

                    int chargeA = charge.get(a) - d1.getDuree() + d2.getDuree();
                    int chargeB = charge.get(b) - d2.getDuree() + d1.getDuree();
                    boolean valide = a.aCompetence(d2.getCategorie()) && b.aCompetence(d1.getCategorie())
                            && a.estDisponible(jour) && b.estDisponible(jour)
                            && chargeA <= Technicien.CAPACITE_JOURNALIERE
                            && chargeB <= Technicien.CAPACITE_JOURNALIERE;
                    if (valide) {
                        Etat v = copie();
                        v.affectees.put(d1, b);
                        v.affectees.put(d2, a);
                        resultat.add(v);
                    }
                }
            }
            return resultat;
        }

        private boolean peutPrendre(Technicien t, Demande d, int chargeActuelle) {
            return t.aCompetence(d.getCategorie())
                    && t.estDisponible(jour)
                    && chargeActuelle + d.getDuree() <= Technicien.CAPACITE_JOURNALIERE;
        }

        Planification versPlanification() {
            List<Affectation> affs = new ArrayList<>();
            affectees.forEach((d, t) -> affs.add(new Affectation(d, t)));
            affs.sort(Comparator
                    .comparingInt((Affectation a) -> Score.calculer(a.demande(), jour)).reversed()
                    .thenComparingInt(a -> a.demande().getId()));
            return new Planification(jour, affs, libres, valeur());
        }
    }
}
