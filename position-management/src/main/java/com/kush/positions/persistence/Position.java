package com.kush.positions.persistence;

import jakarta.persistence.*;

/** Net quantity held in one security. Optimistically locked, so concurrent updates can't be lost. */
@Entity
@Table(name = "positions")
public class Position {

    @Id
    private String securityCode;

    private long quantity;

    @jakarta.persistence.Version
    private long lockVersion;

    protected Position() {
    }

    public Position(String securityCode) {
        this.securityCode = securityCode;
    }

    public void add(long delta) {
        this.quantity += delta;
    }

    public String getSecurityCode() { return securityCode; }
    public long getQuantity() { return quantity; }
}
