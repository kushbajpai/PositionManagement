package com.kush.positions.service;

import com.kush.positions.domain.Outcome;
import com.kush.positions.domain.TradeInstruction;
import com.kush.positions.persistence.Position;
import com.kush.positions.persistence.PositionRepository;
import com.kush.positions.persistence.TradeTransaction;
import com.kush.positions.persistence.TradeTransactionRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Entry point for processing transactions.
 *
 * <p>Concurrency: {@link PositionLedger} row-locks the trade and positions it changes, so updates
 * to a hot security queue up rather than conflict. Two cases can still collide: the first
 * transaction for a brand-new trade or security (two inserts of the same key), and the same
 * (trade_id, version) submitted twice at once (unique constraint). The loser fails with a conflict
 * and is retried in a fresh transaction, where it sees the committed state and is applied on top or
 * recognised as a duplicate or stale. A short, growing, jittered pause between attempts gives the
 * winner time to commit. {@code @Version} columns remain as a safety net.
 */
@Service
public class PositionService {

    static final int MAX_ATTEMPTS = 10;
    private static final Logger log = LoggerFactory.getLogger(PositionService.class);

    private final PositionLedger ledger;
    private final PositionRepository positions;
    private final TradeTransactionRepository transactions;
    private final MeterRegistry meters;

    public PositionService(PositionLedger ledger, PositionRepository positions,
                           TradeTransactionRepository transactions, MeterRegistry meters) {
        this.ledger = ledger;
        this.positions = positions;
        this.transactions = transactions;
        this.meters = meters;
    }

    public Outcome process(TradeInstruction instruction) {
        instruction.checkVersionRules();
        for (int attempt = 1; ; attempt++) {
            try {
                Outcome outcome = ledger.apply(instruction);
                meters.counter("positions.transactions", "outcome", outcome.name()).increment();
                log.info("trade={} version={} action={} outcome={}",
                        instruction.tradeId(), instruction.version(), instruction.action(), outcome);
                return outcome;
            } catch (ConcurrencyFailureException | DataIntegrityViolationException conflict) {
                if (attempt == MAX_ATTEMPTS) {
                    throw conflict;
                }
                meters.counter("positions.retries").increment();
                log.debug("Retrying trade={} version={} after conflict (attempt {})",
                        instruction.tradeId(), instruction.version(), attempt);
                backOff(attempt);
            }
        }
    }

    private static void backOff(int attempt) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(5, 20) * attempt);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while retrying", e);
        }
    }

    public List<Position> positions() {
        return positions.findAllByOrderBySecurityCodeAsc();
    }

    public List<TradeTransaction> transactions() {
        return transactions.findAllByOrderByIdAsc();
    }
}
