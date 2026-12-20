package com.kush.positions.domain;

/**
 * One incoming transaction for a trade, already validated for shape (non-null fields, positive
 * quantity). {@link #checkVersionRules()} enforces the INSERT/UPDATE/CANCEL version contract.
 */
public record TradeInstruction(long tradeId, int version, String securityCode, long quantity, Action action, Side side) {

    public TradeInstruction {
        securityCode = securityCode.trim().toUpperCase();
    }

    /** Throws {@link InvalidInstructionException} if the version doesn't fit the action. */
    public void checkVersionRules() {
        if (action == Action.INSERT && version != 1) {
            throw new InvalidInstructionException("INSERT must be version 1, got version " + version);
        }
        if (action != Action.INSERT && version < 2) {
            throw new InvalidInstructionException(action + " must be version 2 or higher, got version " + version);
        }
    }

    /** What this instruction contributes to its security's position: zero once cancelled. */
    public long contribution() {
        return action == Action.CANCEL ? 0 : side.signed(quantity);
    }
}
