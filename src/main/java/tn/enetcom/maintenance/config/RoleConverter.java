package tn.enetcom.maintenance.config;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tn.enetcom.maintenance.model.Role;

@Converter
public class RoleConverter implements AttributeConverter<Role, String> {

    @Override
    public String convertToDatabaseColumn(Role attribute) {
        return attribute == null ? null : attribute.getDbValue();
    }

    @Override
    public Role convertToEntityAttribute(String dbData) {
        return Role.fromDbValue(dbData);
    }
}
