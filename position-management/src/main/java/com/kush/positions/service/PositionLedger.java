package com.kush.positions.service;

import com.kush.positions.domain.Outcome;
import com.kush.positions.domain.TradeInstruction;
import com.kush.positions.persistence.*;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Applies one transaction inside one database transaction.
 *
 * <p>The highest version of a trade wins. Applying a version means reversing the trade's previous
 * contribution (possibly on a different security) and adding the new one, so the final positions
 * don't depend on the order transactions arrive in.
 *
 * <p>Locking: the trade row and the affected position rows are locked with SELECT ... FOR UPDATE.
 * Position rows are always locked in security-code order, so two updates that move trades between
 * the same two securities can't deadlock.
 */
@Component
class PositionLedger {

    private final TradeTransactionRepository transactions;
    private final TradeRepository trades;
    private final PositionRepository positions;
    private final Clock clock;

    PositionLedger(TradeTransactionRepository transactions, TradeRepository trades,
                   PositionRepository positions, Clock clock) {
        this.transactions = transactions;
        this.trades = trades;
        this.positions = positions;
        this.clock = clock;
    }

    @Transactional
    public Outcome apply(TradeInstruction instruction) {
        if (transactions.existsByTradeIdAndVersion(instruction.tradeId(), instruction.version())) {
            return Outcome.DUPLICATE;
        }

        Optional<Trade> current = trades.findForUpdate(instruction.tradeId());
        Outcome outcome;
        if (current.isPresent() && current.get().getVersion() >= instruction.version()) {
            outcome = Outcome.STALE;
        } else {
            Map<String, Position> locked = lockPositions(instruction, current);
            current.ifPresent(trade -> locked.get(trade.getSecurityCode()).add(-trade.getContribution()));
            locked.get(instruction.securityCode()).add(instruction.contribution());
            current.ifPresentOrElse(trade -> trade.apply(instruction), () -> trades.save(new Trade(instruction)));
            outcome = Outcome.APPLIED;
        }

        transactions.save(new TradeTransaction(instruction, outcome, Instant.now(clock)));
        return outcome;
    }

    /** Locks (or creates at zero) every position this change touches, in a fixed order. */
    private Map<String, Position> lockPositions(TradeInstruction instruction, Optional<Trade> current) {
        TreeSet<String> codes = new TreeSet<>();
        codes.add(instruction.securityCode());
        current.ifPresent(trade -> codes.add(trade.getSecurityCode()));

        Map<String, Position> locked = new TreeMap<>();
        for (String code : codes) {
            locked.put(code, positions.findForUpdate(code).orElseGet(() -> positions.save(new Position(code))));
        }
        return locked;
    }
}
