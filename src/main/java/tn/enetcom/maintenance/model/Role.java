package tn.enetcom.maintenance.model;

public enum Role {
    DEMANDEUR, TECHNICIEN, RESPONSABLE;

    public String getDbValue() {
        return switch (this) {
            case DEMANDEUR -> "demandeur";
            case TECHNICIEN -> "technicien";
            case RESPONSABLE -> "responsable_maintenance";
        };
    }

    public static Role fromDbValue(String value) {
        if (value == null) {
            return null;
        }
        return switch (value.trim().toLowerCase()) {
            case "responsable_maintenance", "responsable" -> RESPONSABLE;
            case "technicien" -> TECHNICIEN;
            case "demandeur" -> DEMANDEUR;
            default -> throw new IllegalArgumentException("Rôle DB inconnu : " + value);
        };
    }
}
