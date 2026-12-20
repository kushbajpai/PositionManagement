package com.kush.positions.domain;

public enum Side {
    BUY(1),
    SELL(-1);

    private final int sign;

    Side(int sign) {
        this.sign = sign;
    }

    /** Signed quantity: buys add to a position, sells subtract. */
    public long signed(long quantity) {
        return sign * quantity;
    }
}
