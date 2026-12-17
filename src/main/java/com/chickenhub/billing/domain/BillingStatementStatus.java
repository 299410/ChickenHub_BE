package com.chickenhub.billing.domain;

/**
 * Billing Statement lifecycle per BRS v3.0 Section 6: DRAFT -> ISSUED -> CLOSED (or CANCELLED).
 */
public enum BillingStatementStatus {
    DRAFT,
    ISSUED,
    CLOSED,
    CANCELLED
}
