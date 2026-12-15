package optimisation.modele;

public record ComparaisonResultat(Planification algorithme, Planification ordreArrivee) {

    public int valeurAlgorithme() { return algorithme.getValeurTotale(); }
    public int valeurOrdreArrivee() { return ordreArrivee.getValeurTotale(); }

    public int critiquesNonTraiteesAlgorithme() { return algorithme.getNbCritiquesNonTraitees(); }
    public int critiquesNonTraiteesOrdreArrivee() { return ordreArrivee.getNbCritiquesNonTraitees(); }

    public int gain() { return valeurAlgorithme() - valeurOrdreArrivee(); }

    @Override
    public String toString() {
        return "Algorithme    : valeur " + valeurAlgorithme()
                + ", critiques non traitées " + critiquesNonTraiteesAlgorithme() + "\n"
                + "Ordre arrivée : valeur " + valeurOrdreArrivee()
                + ", critiques non traitées " + critiquesNonTraiteesOrdreArrivee();
    }
}