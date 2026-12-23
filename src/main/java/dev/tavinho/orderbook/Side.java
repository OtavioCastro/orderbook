package dev.tavinho.orderbook;

public enum Side {
    BUY,
    SELL;

    public Side opposite() {
        return this == Side.BUY ? Side.SELL : Side.BUY;
    }
}