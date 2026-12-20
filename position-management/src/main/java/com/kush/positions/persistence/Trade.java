package com.kush.positions.persistence;

import com.kush.positions.domain.TradeInstruction;
import jakarta.persistence.*;

/** The latest applied version of a trade, and what it currently contributes to its security. */
@Entity
@Table(name = "trades")
public class Trade {

    @Id
    private Long tradeId;

    private int version;
    private String securityCode;
    private long contribution;

    @jakarta.persistence.Version
    private long lockVersion;

    protected Trade() {
    }

    public Trade(TradeInstruction instruction) {
        this.tradeId = instruction.tradeId();
        apply(instruction);
    }

    public void apply(TradeInstruction instruction) {
        this.version = instruction.version();
        this.securityCode = instruction.securityCode();
        this.contribution = instruction.contribution();
    }

    public Long getTradeId() { return tradeId; }
    public int getVersion() { return version; }
    public String getSecurityCode() { return securityCode; }
    public long getContribution() { return contribution; }
}
