package tn.enetcom.maintenance.config;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tn.enetcom.maintenance.model.Competence;

@Converter
public class CompetenceConverter implements AttributeConverter<Competence, String> {

    @Override
    public String convertToDatabaseColumn(Competence attribute) {
        return attribute == null ? null : attribute.name().toLowerCase();
    }

    @Override
    public Competence convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        return Competence.valueOf(dbData.trim().toUpperCase());
    }
}
