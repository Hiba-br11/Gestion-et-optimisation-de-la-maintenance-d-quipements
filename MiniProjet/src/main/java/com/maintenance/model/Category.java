package com.maintenance.model;

public enum Category {
    RESEAU("Réseau"),
    MATERIEL("Matériel"),
    LOGICIEL("Logiciel");

    private final String label;

    Category(String label) { this.label = label; }

    public String getLabel() { return label; }
}