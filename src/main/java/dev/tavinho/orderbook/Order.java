package dev.tavinho.orderbook;

public class Order {
    private final long orderId;
    private final Side side;
    private final long price;
    private long remainingQuantity;

    public Order(long orderId, Side side, long price, long remainingQuantity) {
        this.orderId = orderId;
        this.side = side;
        this.price = price;
        this.remainingQuantity = remainingQuantity;
    }

    public long getOrderId() {
        return orderId;
    }

    public Side getSide() {
        return side;
    }

    public long getPrice() {
        return price;
    }

    public long getRemainingQuantity() {
        return remainingQuantity;
    }

    public void fill(long qty) {
        if(qty < 1 || qty > this.remainingQuantity) throw new IllegalArgumentException("qty inválida: " + qty);
        this.remainingQuantity -= qty;
    }

    public boolean isFilled() {
        return this.remainingQuantity == 0;
    }
}
