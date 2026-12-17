package dev.tavinho.orderbook;

/**
 * Uma execução entre uma ordem agressora (taker) e uma ordem que estava no livro (maker).
 *
 * @param makerOrderId id da ordem que já estava no livro
 * @param takerOrderId id da ordem que chegou e cruzou o spread
 * @param price        preço em ticks — sempre o preço da ordem maker
 * @param quantity     quantidade executada
 */
public record Trade(long makerOrderId, long takerOrderId, long price, long quantity) {
}
