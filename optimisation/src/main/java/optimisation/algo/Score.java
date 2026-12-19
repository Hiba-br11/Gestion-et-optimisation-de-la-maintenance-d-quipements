package optimisation.algo;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import optimisation.modele.Demande;

public final class Score {

    private Score() { } // classe utilitaire : pas d'instance

    public static int calculer(Demande d, LocalDate jour) {
        long joursAttente = ChronoUnit.DAYS.between(d.getDateSignalement(), jour);
        if (joursAttente < 0) {
            throw new IllegalArgumentException(
                "La demande " + d + " est signalée après le jour planifié " + jour);
        }
        return d.getPriorite().getPoids() * (int) (1 + joursAttente);
    }
}