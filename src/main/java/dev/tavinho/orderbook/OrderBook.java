package dev.tavinho.orderbook;

import java.util.*;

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

    private final TreeMap<Long, ArrayDeque<Order>> orderSell = new TreeMap<>(); // ordem natural -> menor
    private final TreeMap<Long, ArrayDeque<Order>> orderBuy = new TreeMap<>(Comparator.reverseOrder()); // ordem reversa, para o melhor preço de compra aparecer primeiro.

    /**
     * Envia uma ordem limitada.
     *
     * @return as execuções geradas, na ordem em que aconteceram (vazia se nada cruzou)
     * @throws IllegalArgumentException se price <= 0, quantity <= 0, side null
     *                                  ou orderId já estiver ativo no livro
     */
    public List<Trade> submit(long orderId, Side side, long price, long quantity) {

        TreeMap<Long, ArrayDeque<Order>> orderToSubmit = levelsFor(side);
        TreeMap<Long, ArrayDeque<Order>> opposite = levelsFor(side.opposite());

        List<Trade> trades = new ArrayList<>();

        Order taker = new Order(orderId, side, price, quantity);

        long makerPrice = bestPrice(side.opposite());

        ArrayDeque<Order> ordersToCheck = opposite.get(makerPrice); // Busca na estrutura oposta

        while(
                ordersToCheck != null
                && crosses(taker.getPrice(), makerPrice, side)
                && !taker.isFilled()
        ) {

            Order maker = ordersToCheck.getFirst();
            long tradeQuantity = Math.min(taker.getRemainingQuantity(), maker.getRemainingQuantity());
            taker.fill(tradeQuantity);
            maker.fill(tradeQuantity);

            if(maker.isFilled()){
                ordersToCheck.removeFirst();
                if(ordersToCheck.isEmpty()) {
                    opposite.remove(maker.getPrice());
                }
            }

            trades.add(new Trade(maker.getOrderId(), taker.getOrderId(), maker.getPrice(), tradeQuantity));

            makerPrice = bestPrice(side.opposite());
            ordersToCheck = opposite.get(makerPrice);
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
    public long bestBid() { return bestPrice(Side.BUY); }

    /** Menor preço de venda no livro, ou NO_PRICE. */
    public long bestAsk() { return bestPrice(Side.SELL); }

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

    private long bestPrice(Side side) {
        TreeMap<Long, ArrayDeque<Order>> levels = levelsFor(side);
        return levels.isEmpty() ? NO_PRICE : levels.firstKey();
    }

    private boolean crosses(long takerPrice, long makerPrice, Side side) {
        if (side == Side.BUY) return takerPrice >= makerPrice; // Se COMPRA, valor da ordem é maior ou igual ao melhor valor de VENDA
        return takerPrice <= makerPrice; // Se VENDA, valor da ordem é menor ou igual ao melhor valor de COMPRA.
    }
}
