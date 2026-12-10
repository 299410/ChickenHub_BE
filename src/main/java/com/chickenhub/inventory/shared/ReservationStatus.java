package com.chickenhub.inventory.shared;

/**
 * Lifecycle state of an inventory reservation (Material or Finished Goods).
 */
public enum ReservationStatus {
    ACTIVE,
    CONSUMED,
    RELEASED
}
