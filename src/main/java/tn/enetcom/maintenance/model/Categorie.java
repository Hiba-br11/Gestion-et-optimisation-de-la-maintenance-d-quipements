package tn.enetcom.maintenance.model;

import jakarta.persistence.AttributeConverter;

public class Categorie {
    // La catégorie d'une demande est la compétence requise
    public static class Conv implements AttributeConverter<Competence, String> {
        public String convertToDatabaseColumn(Competence c) { return c == null ? null : c.name().toLowerCase(); }
        public Competence convertToEntityAttribute(String s) { return s == null ? null : Competence.valueOf(s.toUpperCase()); }
    }
}
