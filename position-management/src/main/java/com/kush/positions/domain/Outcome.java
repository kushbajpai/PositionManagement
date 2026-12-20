package com.kush.positions.domain;

/** What happened to a transaction. */
public enum Outcome {
    /** The highest version seen so far for its trade: positions were updated. */
    APPLIED,
    /** A newer version of the trade was already applied: recorded for audit, positions unchanged. */
    STALE,
    /** This exact trade ID and version was already received: ignored. */
    DUPLICATE
}
