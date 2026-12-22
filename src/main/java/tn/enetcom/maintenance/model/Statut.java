package tn.enetcom.maintenance.model;

import jakarta.persistence.AttributeConverter;

public enum Statut {
    OUVERTE, ASSIGNEE, EN_COURS, TERMINEE, ANNULEE;

    public boolean peutPasserA(Statut suivant) {
        return switch (this) {
            case OUVERTE -> suivant == ASSIGNEE || suivant == ANNULEE;
            case ASSIGNEE -> suivant == EN_COURS || suivant == ANNULEE;
            case EN_COURS -> suivant == TERMINEE || suivant == ANNULEE;
            case TERMINEE, ANNULEE -> false;
        };
    }

    public static class Conv implements AttributeConverter<Statut, String> {
        public String convertToDatabaseColumn(Statut s) { return s == null ? null : s.name().toLowerCase(); }
        public Statut convertToEntityAttribute(String s) { return s == null ? null : Statut.valueOf(s.toUpperCase()); }
    }
}
