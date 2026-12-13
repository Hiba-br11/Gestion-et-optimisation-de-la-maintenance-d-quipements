package com.maintenance.model;

import java.util.Map;
import java.util.Set;

public enum Status {
    OUVERTE, ASSIGNEE, EN_COURS, TERMINEE, ANNULEE;

    private static final Map<Status, Set<Status>> ALLOWED = Map.of(
            OUVERTE,  Set.of(ASSIGNEE, ANNULEE),
            ASSIGNEE, Set.of(EN_COURS, ANNULEE),
            EN_COURS, Set.of(TERMINEE, ANNULEE),
            TERMINEE, Set.of(),
            ANNULEE,  Set.of()
    );

    public boolean canGoTo(Status next) {
        return ALLOWED.get(this).contains(next);
    }

    public boolean isFinal() {
        return this == TERMINEE || this == ANNULEE;
    }
}