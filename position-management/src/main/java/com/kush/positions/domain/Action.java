package com.kush.positions.domain;

/** What a transaction does to its trade. */
public enum Action {
    /** Opens a trade. Always version 1. */
    INSERT,
    /** Replaces the trade's security, quantity or side. Version 2 or higher. */
    UPDATE,
    /** Removes the trade's effect on positions. Version 2 or higher. */
    CANCEL
}
