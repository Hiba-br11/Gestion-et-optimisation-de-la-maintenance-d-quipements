package tn.enetcom.maintenance.model;

import jakarta.persistence.AttributeConverter;

public enum Priorite {
    CRITIQUE, HAUTE, NORMALE, BASSE;

    // La base stocke les valeurs en minuscules
    public static class Conv implements AttributeConverter<Priorite, String> {
        public String convertToDatabaseColumn(Priorite p) { return p == null ? null : p.name().toLowerCase(); }
        public Priorite convertToEntityAttribute(String s) { return s == null ? null : Priorite.valueOf(s.toUpperCase()); }
    }
}
