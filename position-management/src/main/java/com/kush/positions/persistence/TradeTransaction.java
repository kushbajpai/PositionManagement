package com.kush.positions.persistence;

import com.kush.positions.domain.Action;
import com.kush.positions.domain.Outcome;
import com.kush.positions.domain.Side;
import com.kush.positions.domain.TradeInstruction;
import jakarta.persistence.*;
import java.time.Instant;

/** Append-only log of every transaction received. Unique on (trade_id, version). */
@Entity
@Table(name = "trade_transactions")
public class TradeTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long tradeId;
    private int version;
    private String securityCode;
    private long quantity;

    @Enumerated(EnumType.STRING)
    private Action action;

    @Enumerated(EnumType.STRING)
    private Side side;

    @Enumerated(EnumType.STRING)
    private Outcome outcome;

    private Instant receivedAt;

    protected TradeTransaction() {
    }

    public TradeTransaction(TradeInstruction instruction, Outcome outcome, Instant receivedAt) {
        this.tradeId = instruction.tradeId();
        this.version = instruction.version();
        this.securityCode = instruction.securityCode();
        this.quantity = instruction.quantity();
        this.action = instruction.action();
        this.side = instruction.side();
        this.outcome = outcome;
        this.receivedAt = receivedAt;
    }

    public Long getId() { return id; }
    public long getTradeId() { return tradeId; }
    public int getVersion() { return version; }
    public String getSecurityCode() { return securityCode; }
    public long getQuantity() { return quantity; }
    public Action getAction() { return action; }
    public Side getSide() { return side; }
    public Outcome getOutcome() { return outcome; }
    public Instant getReceivedAt() { return receivedAt; }
}
