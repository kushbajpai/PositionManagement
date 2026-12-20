package com.kush.positions.api;

import com.kush.positions.domain.Action;
import com.kush.positions.domain.Outcome;
import com.kush.positions.domain.Side;
import com.kush.positions.persistence.Position;
import com.kush.positions.persistence.TradeTransaction;
import java.time.Instant;

/** Response bodies. Entities never leave the service, so the API can change independently of the schema. */
final class Responses {

    private Responses() {
    }

    record ProcessingResult(long tradeId, int version, Outcome outcome) {
    }

    record PositionView(String securityCode, long quantity) {
        static PositionView of(Position p) {
            return new PositionView(p.getSecurityCode(), p.getQuantity());
        }
    }

    record TransactionView(long id, long tradeId, int version, String securityCode, long quantity,
                           Action action, Side side, Outcome outcome, Instant receivedAt) {
        static TransactionView of(TradeTransaction t) {
            return new TransactionView(t.getId(), t.getTradeId(), t.getVersion(), t.getSecurityCode(),
                    t.getQuantity(), t.getAction(), t.getSide(), t.getOutcome(), t.getReceivedAt());
        }
    }
}
