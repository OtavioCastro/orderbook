# Fase 1: modelo e matching preço-tempo

## Objetivo
Fazer `mvn test` passar os 27 testes de `OrderBookTest`, implementando `OrderBook`.

## O que já vem pronto
- `Side`: BUY / SELL
- `Trade`: record (makerOrderId, takerOrderId, price, quantity)
- `OrderBook`: a API pública, com todos os métodos lançando `UnsupportedOperationException`
- `OrderBookTest`: a especificação. Não mexa nos testes; se discordar de algum, anote o porquê.

## O que é seu
- A classe `Order` (campos, mutabilidade, o que guardar)
- As estruturas internas do livro: níveis de preço, fila dentro do nível, índice por id
- A regra de matching

## Regras (resumo)
1. Uma compra cruza se `preço da compra >= melhor venda`; uma venda cruza se `preço da venda <= melhor compra`.
2. Executa contra o melhor preço primeiro; no mesmo preço, a ordem mais antiga primeiro.
3. O negócio sai no preço da ordem que já estava no livro (maker).
4. A sobra da agressora entra no livro; a sobra da passiva continua no lugar dela na fila.
5. Uma ordem rejeitada (IllegalArgumentException) não pode alterar o livro.

## Como rodar
```
mvn test
```
Sugestão: vá por grupo de testes (`Resting` → `Matching` → `Priority` → `Cancel` → `Validation`).

## Restrição
Use só a biblioteca padrão do Java. Correção primeiro; performance é a Fase 2+.
