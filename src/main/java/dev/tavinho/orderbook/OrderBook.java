package dev.tavinho.orderbook;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/**
 * Livro de ofertas de um único instrumento, com matching por prioridade preço-tempo.
 * Convenções:
 *  - Preço em ticks (long, sempre > 0). Nada de double nem BigDecimal.
 *  - Quantidade em long, sempre > 0.
 *  - Só ordens limitadas: a ordem executa o que cruzar e o resto fica no livro.
 */
public class OrderBook {

    /** Valor devolvido por bestBid()/bestAsk() quando o lado está vazio. */
    public static final long NO_PRICE = -1L;

    private final TreeMap<Long, ArrayDeque<Order>> orderBuy = new TreeMap<>();
    private final TreeMap<Long, ArrayDeque<Order>> orderSell = new TreeMap<>();

    /**
     * Envia uma ordem limitada.
     *
     * @return as execuções geradas, na ordem em que aconteceram (vazia se nada cruzou)
     * @throws IllegalArgumentException se price <= 0, quantity <= 0, side null
     *                                  ou orderId já estiver ativo no livro
     */
    public List<Trade> submit(long orderId, Side side, long price, long quantity) {

        TreeMap<Long, ArrayDeque<Order>> orderToSubmit = levelsFor(side);

        List<Trade> trades = new ArrayList<>();

        Order taker = new Order(orderId, side, price, quantity);

        long bestValue = 0;

        if(side == Side.BUY) {
            bestValue = this.bestAsk();

            ArrayDeque<Order> ordersToCheck = orderSell.get(bestValue); // Busca na estrutura oposta

            while(ordersToCheck != null && taker.getPrice() >= bestValue && !taker.isFilled()) {
                Order maker = ordersToCheck.getFirst();
                long tradeQuantity = Math.min(taker.getRemainingQuantity(), maker.getRemainingQuantity());
                taker.fill(tradeQuantity);
                maker.fill(tradeQuantity);

                if(maker.isFilled()){
                    ordersToCheck.removeFirst();
                    if(ordersToCheck.isEmpty()) {
                        orderSell.remove(maker.getPrice());
                    }
                }

                trades.add(new Trade(maker.getOrderId(), taker.getOrderId(), maker.getPrice(), tradeQuantity));

                bestValue = this.bestAsk();
                ordersToCheck = orderSell.get(bestValue);
            }
        }

        if(side == Side.SELL) {
            bestValue = this.bestBid();
            ArrayDeque<Order> ordersToCheck = orderBuy.get(bestValue); // Busca na estrutura oposta
            while(ordersToCheck != null && taker.getPrice() <= bestValue && !taker.isFilled()) {

                Order maker = ordersToCheck.getFirst();
                long tradeQuantity = Math.min(taker.getRemainingQuantity(), maker.getRemainingQuantity());
                taker.fill(tradeQuantity);
                maker.fill(tradeQuantity);

                if(maker.isFilled()){
                    ordersToCheck.removeFirst();
                    if(ordersToCheck.isEmpty()) {
                        orderBuy.remove(maker.getPrice());
                    }
                }

                trades.add(new Trade(maker.getOrderId(), taker.getOrderId(), maker.getPrice(), tradeQuantity));

                bestValue = this.bestBid();
                ordersToCheck = orderBuy.get(bestValue);

            }
        }

        if(!taker.isFilled()) {
            ArrayDeque<Order> orderArray = orderToSubmit.computeIfAbsent(price, k -> new ArrayDeque<>());
            orderArray.addLast(taker);
        }

        return trades;
    }

    /**
     * Cancela uma ordem que está descansando no livro.
     *
     * @return true se a ordem existia e foi removida; false caso contrário
     *         (id desconhecido, já executada por completo ou já cancelada)
     */
    public boolean cancel(long orderId) {
        throw new UnsupportedOperationException("TODO");
    }

    /** Maior preço de compra no livro, ou NO_PRICE. */
    public long bestBid() {
        return orderBuy.isEmpty() ? NO_PRICE : orderBuy.lastKey();
    }

    /** Menor preço de venda no livro, ou NO_PRICE. */
    public long bestAsk() {
        return orderSell.isEmpty() ? NO_PRICE : orderSell.firstKey();
    }

    /** Soma das quantidades restantes em um nível de preço (0 se o nível não existe). */
    public long volumeAt(Side side, long price) {
        TreeMap<Long, ArrayDeque<Order>> orderToVolume = levelsFor(side);

        ArrayDeque<Order> orderToVolumeByPrice = orderToVolume.get(price);

        return orderToVolumeByPrice != null ? orderToVolumeByPrice.stream().mapToLong(Order::getRemainingQuantity).sum() : 0;
    }

    /** Número de ordens em um nível de preço (0 se o nível não existe). */
    public int orderCountAt(Side side, long price) {
        TreeMap<Long, ArrayDeque<Order>> orderToCount = levelsFor(side);

        ArrayDeque<Order> orderToCountByPrice = orderToCount.get(price);

        return orderToCountByPrice != null ? orderToCountByPrice.size() : 0;
    }

    private TreeMap<Long, ArrayDeque<Order>> levelsFor(Side side) {
        if (side == null) throw new IllegalArgumentException("O Side não pode ser nulo");
        return side == Side.BUY ? orderBuy : orderSell;
    }
}
