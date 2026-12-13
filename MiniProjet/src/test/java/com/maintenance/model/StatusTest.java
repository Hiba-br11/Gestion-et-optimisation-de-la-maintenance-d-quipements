package com.maintenance.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StatusTest {

    @Test
    void allowsOnlyTheDefinedWorkflowTransitions() {
        assertTrue(Status.OUVERTE.canGoTo(Status.ASSIGNEE));
        assertTrue(Status.OUVERTE.canGoTo(Status.ANNULEE));
        assertTrue(Status.ASSIGNEE.canGoTo(Status.EN_COURS));
        assertTrue(Status.ASSIGNEE.canGoTo(Status.ANNULEE));
        assertTrue(Status.EN_COURS.canGoTo(Status.TERMINEE));
        assertTrue(Status.EN_COURS.canGoTo(Status.ANNULEE));

        assertFalse(Status.OUVERTE.canGoTo(Status.EN_COURS));
        assertFalse(Status.OUVERTE.canGoTo(Status.TERMINEE));
        assertFalse(Status.ASSIGNEE.canGoTo(Status.TERMINEE));
        assertFalse(Status.TERMINEE.canGoTo(Status.ANNULEE));
        assertFalse(Status.ANNULEE.canGoTo(Status.OUVERTE));
    }

    @Test
    void onlyFinishedAndCancelledStatusesAreFinal() {
        assertFalse(Status.OUVERTE.isFinal());
        assertFalse(Status.ASSIGNEE.isFinal());
        assertFalse(Status.EN_COURS.isFinal());
        assertTrue(Status.TERMINEE.isFinal());
        assertTrue(Status.ANNULEE.isFinal());
    }
}
