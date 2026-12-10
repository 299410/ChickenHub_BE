package com.chickenhub.production.domain;

/**
 * 5-state Production Plan lifecycle (docs/domain/state-machines.md):
 * PLANNED -> READY_TO_PRODUCE -> IN_PRODUCTION -> COMPLETED
 * PLANNED | READY_TO_PRODUCE -> CANCELLED
 */
public enum ProductionPlanStatus {
    PLANNED,
    READY_TO_PRODUCE,
    IN_PRODUCTION,
    COMPLETED,
    CANCELLED
}
