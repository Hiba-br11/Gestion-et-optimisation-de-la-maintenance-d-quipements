package optimisation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import optimisation.algo.Score;
import optimisation.modele.Categorie;
import optimisation.modele.Demande;
import optimisation.modele.Priorite;

class ScoreTest {

    private static final LocalDate J16 = LocalDate.of(2026, 11, 16);
    private static final LocalDate J17 = LocalDate.of(2026, 11, 17);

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

    @Test
    void scoresDuScenario5() {
        assertEquals(32, Score.calculer(d6(), J16));
        assertEquals(20, Score.calculer(d8(), J16));
        assertEquals(14, Score.calculer(d7(), J16));
        assertEquals(12, Score.calculer(d9(), J16));
        assertEquals(8,  Score.calculer(d5(), J16));
    }

    @Test
    void scoresDuScenario7() {
        Demande d5 = d5();
        d5.setPriorite(Priorite.CRITIQUE);         
        assertEquals(72, Score.calculer(d5, J17));  // 8 x (1 + 8)
        assertEquals(14, Score.calculer(d9(), J17)); // 2 x (1 + 6)
    }
    
    @Test
    void jourAvantSignalementRefuse() {
        assertThrows(IllegalArgumentException.class,
            () -> Score.calculer(d6(), LocalDate.of(2026, 11, 10)));
    }
}
