package com.maintenance.exception;

public class BusinessRuleException extends RuntimeException {

    private final RuleViolation violation;

    public BusinessRuleException(RuleViolation violation) {
        super(violation.getMessage());
        this.violation = violation;
    }

    /** Adds a precise detail, e.g. "6 h + 3 h = 9 h pour 8 h disponibles". */
    public BusinessRuleException(RuleViolation violation, String detail) {
        super(violation.getMessage() + " " + detail);
        this.violation = violation;
    }

    public RuleViolation getViolation() { return violation; }
    public int getHttpStatus()          { return violation.getHttpStatus(); }
}