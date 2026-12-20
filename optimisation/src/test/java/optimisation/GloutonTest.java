package optimisation;

import optimisation.algo.Comparaison;
import optimisation.modele.ComparaisonResultat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import optimisation.algo.Glouton;
import optimisation.modele.Affectation;
import optimisation.modele.Categorie;
import optimisation.modele.Demande;
import optimisation.modele.Planification;
import optimisation.modele.Priorite;
import optimisation.modele.Technicien;

import optimisation.algo.RechercheLocale;

class GloutonTest {

    private static final LocalDate J16 = LocalDate.of(2026, 11, 16);
    private static final LocalDate J17 = LocalDate.of(2026, 11, 17);
    private static final LocalDate J23 = LocalDate.of(2026, 11, 23);

    private final Technicien samir = new Technicien(1, "Samir", Set.of(Categorie.RESEAU, Categorie.MATERIEL), Set.of());
    private final Technicien hela  = new Technicien(2, "Hela",  Set.of(Categorie.MATERIEL, Categorie.LOGICIEL), Set.of());
    private final Technicien walid = new Technicien(3, "Walid", Set.of(Categorie.LOGICIEL), Set.of());
    private final List<Technicien> techs = List.of(samir, hela, walid);

    private Demande d2() { 
    	return new Demande(2, Categorie.RESEAU, Priorite.HAUTE, 3, LocalDate.of(2026, 11, 20)); 
    }
    private Demande d3() { 
    	return new Demande(3, Categorie.MATERIEL, Priorite.NORMALE, 2, LocalDate.of(2026, 11, 20)); 
    }
    private Demande d5() { 
    	return new Demande(5, Categorie.MATERIEL, Priorite.BASSE, 4, LocalDate.of(2026, 11, 9)); 
    }
    private Demande d6() { 
    	return new Demande(6, Categorie.RESEAU, Priorite.CRITIQUE, 6, LocalDate.of(2026, 11, 13)); 
    }
    private Demande d7() { 
    	return new Demande(7, Categorie.MATERIEL, Priorite.NORMALE, 3, LocalDate.of(2026, 11, 10)); 
    }
    private Demande d8() { 
    	return new Demande(8, Categorie.LOGICIEL, Priorite.HAUTE, 5, LocalDate.of(2026, 11, 12)); 
    }
    private Demande d9() { 
    	return new Demande(9, Categorie.RESEAU, Priorite.NORMALE, 4, LocalDate.of(2026, 11, 11)); 
    }

    private Map<Integer, String> affectationsParId(Planification p) {
        Map<Integer, String> m = new HashMap<>();
        for (Affectation a : p.getAffectations()) {
            m.put(a.demande().getId(), a.technicien().getPrenom());
        }
        return m;
    }

    @Test
    void scenario5Glouton() {
        List<Demande> ouvertes = List.of(d5(), d6(), d7(), d8(), d9(), d2(), d3());

        Planification p = Glouton.planifierGlouton(J16, ouvertes, techs, Map.of());

        assertEquals(66, p.getValeurTotale());
        assertEquals(Map.of(6, "Samir", 8, "Hela", 7, "Hela"), affectationsParId(p));
        assertEquals(Set.of(9, 5),
                p.getNonAffectees().stream().map(Demande::getId).collect(Collectors.toSet()));
    }
    
    @Test
    void scenario5ComparaisonOrdreArrivee() {
        List<Demande> ouvertes = List.of(d5(), d6(), d7(), d8(), d9(), d2(), d3());

        ComparaisonResultat c = Comparaison.comparer(J16, ouvertes, techs, Map.of());

        assertEquals(66, c.valeurAlgorithme());
        assertEquals(0, c.critiquesNonTraiteesAlgorithme());

        assertEquals(54, c.valeurOrdreArrivee());
        assertEquals(1, c.critiquesNonTraiteesOrdreArrivee());   
        assertEquals(Set.of(5, 7, 9, 8), c.ordreArrivee().getAffectations().stream()
                .map(a -> a.demande().getId()).collect(Collectors.toSet()));
        assertEquals(12, c.gain());
    }
    
    @Test
    void scenario7ReOptimisation() {
        Demande d5 = d5();
        d5.setPriorite(Priorite.CRITIQUE);   
        List<Demande> ouvertes = List.of(d5, d9(), d2(), d3());
        Planification p = Glouton.planifierGlouton(J17, ouvertes, techs, Map.of());
        assertEquals(86, p.getValeurTotale());                              
        assertEquals(Map.of(5, "Hela", 9, "Samir"), affectationsParId(p));
        assertTrue(p.getNonAffectees().isEmpty());
    }

    @Test
    void technicienIndisponibleNeRecoitRien() {
        Technicien helaAbsente = new Technicien(2, "Hela",Set.of(Categorie.MATERIEL, Categorie.LOGICIEL), Set.of(J23));
        Planification p = Glouton.planifierGlouton(J23, List.of(d3()),List.of(helaAbsente), Map.of());
        assertTrue(p.getAffectations().isEmpty());
        assertEquals(1, p.getNonAffectees().size());                        
    }

    @Test
    void capaciteJournaliereRespectee() {
        Map<Technicien, Integer> charge = Map.of(samir, 6);                 
        Planification p = Glouton.planifierGlouton(J23, List.of(d2()), techs, charge);
        assertTrue(p.getAffectations().isEmpty());
        assertEquals(1, p.getNonAffectees().size());
    }

    @Test
    void capaciteExactementAtteinteAcceptee() {
        Map<Technicien, Integer> charge = Map.of(samir, 6);
        Demande reseau2h = new Demande(10, Categorie.RESEAU, Priorite.NORMALE, 2, LocalDate.of(2026, 11, 20));
        Planification p = Glouton.planifierGlouton(J23, List.of(reseau2h), techs, charge);
        assertEquals(Map.of(10, "Samir"), affectationsParId(p));
    }
    @Test
    void scenario5RechercheLocaleAtteint74() {
        List<Demande> ouvertes = List.of(d5(), d6(), d7(), d8(), d9(), d2(), d3());
        Planification glouton = Glouton.planifierGlouton(J16, ouvertes, techs, Map.of());
        Planification amelioree = RechercheLocale.ameliorer(glouton, techs, Map.of());

        assertEquals(74, amelioree.getValeurTotale());
        assertEquals(Map.of(6, "Samir", 8, "Walid", 7, "Hela", 5, "Hela"), affectationsParId(amelioree));
        assertEquals(Set.of(9),amelioree.getNonAffectees().stream().map(Demande::getId).collect(Collectors.toSet()));
    }

    @Test
    void rechercheLocaleNeDegradeJamais() {
        Demande d5 = d5();
        d5.setPriorite(Priorite.CRITIQUE);
        List<Demande> ouvertes = List.of(d5, d9(), d2(), d3());
        Planification glouton = Glouton.planifierGlouton(J17, ouvertes, techs, Map.of());

        Planification amelioree = RechercheLocale.ameliorer(glouton, techs, Map.of());

        assertEquals(86, glouton.getValeurTotale());
        assertEquals(86, amelioree.getValeurTotale());   
    }

    @Test
    void rechercheLocaleRespecteLesContraintes() {
        List<Demande> ouvertes = List.of(d5(), d6(), d7(), d8(), d9());
        Planification glouton = Glouton.planifierGlouton(J16, ouvertes, techs, Map.of());
        Planification amelioree = RechercheLocale.ameliorer(glouton, techs, Map.of());

        Map<String, Integer> charges = new HashMap<>();
        for (Affectation a : amelioree.getAffectations()) {
            assertTrue(a.technicien().aCompetence(a.demande().getCategorie()));
            charges.merge(a.technicien().getPrenom(), a.demande().getDuree(), Integer::sum);
        }
        charges.values().forEach(c -> assertTrue(c <= 8));
    }
}
