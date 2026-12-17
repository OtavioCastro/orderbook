package dev.tavinho.orderbook;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dev.tavinho.orderbook.OrderBook.NO_PRICE;
import static dev.tavinho.orderbook.Side.BUY;
import static dev.tavinho.orderbook.Side.SELL;
import static org.junit.jupiter.api.Assertions.*;

class OrderBookTest {

    private OrderBook book;

    @BeforeEach
    void setUp() {
        book = new OrderBook();
    }

    @Nested
    @DisplayName("Livro sem cruzamento")
    class Resting {

        @Test
        void livroVazioNaoTemMelhorPreco() {
            assertEquals(NO_PRICE, book.bestBid());
            assertEquals(NO_PRICE, book.bestAsk());
        }

        @Test
        void ordensQueNaoCruzamFicamNoLivro() {
            assertTrue(book.submit(1, BUY, 100, 10).isEmpty());
            assertTrue(book.submit(2, SELL, 101, 5).isEmpty());

            assertEquals(100, book.bestBid());
            assertEquals(101, book.bestAsk());
            assertEquals(10, book.volumeAt(BUY, 100));
            assertEquals(5, book.volumeAt(SELL, 101));
        }

        @Test
        void melhorPrecoDeCadaLado() {
            book.submit(1, BUY, 98, 1);
            book.submit(2, BUY, 100, 1);
            book.submit(3, BUY, 99, 1);
            book.submit(4, SELL, 105, 1);
            book.submit(5, SELL, 103, 1);
            book.submit(6, SELL, 104, 1);

            assertEquals(100, book.bestBid());
            assertEquals(103, book.bestAsk());
        }

        @Test
        void variasOrdensNoMesmoNivelSomamVolume() {
            book.submit(1, BUY, 100, 10);
            book.submit(2, BUY, 100, 7);

            assertEquals(17, book.volumeAt(BUY, 100));
            assertEquals(2, book.orderCountAt(BUY, 100));
        }
    }

    @Nested
    @DisplayName("Execução")
    class Matching {

        @Test
        void execucaoTotal() {
            book.submit(1, SELL, 100, 10);
            List<Trade> trades = book.submit(2, BUY, 100, 10);

            assertEquals(List.of(new Trade(1, 2, 100, 10)), trades);
            assertEquals(NO_PRICE, book.bestBid());
            assertEquals(NO_PRICE, book.bestAsk());
            assertEquals(0, book.orderCountAt(SELL, 100));
        }

        @Test
        void execucaoParcial_sobraDaAgressoraFicaNoLivro() {
            book.submit(1, SELL, 100, 5);
            List<Trade> trades = book.submit(2, BUY, 100, 8);

            assertEquals(List.of(new Trade(1, 2, 100, 5)), trades);
            assertEquals(NO_PRICE, book.bestAsk());
            assertEquals(100, book.bestBid());
            assertEquals(3, book.volumeAt(BUY, 100));
        }

        @Test
        void execucaoParcial_sobraDaPassivaContinuaNoLivro() {
            book.submit(1, SELL, 100, 10);
            List<Trade> trades = book.submit(2, BUY, 100, 4);

            assertEquals(List.of(new Trade(1, 2, 100, 4)), trades);
            assertEquals(6, book.volumeAt(SELL, 100));
            assertEquals(NO_PRICE, book.bestBid());
        }

        @Test
        void negocioSaiNoPrecoDaOrdemQueEstavaNoLivro() {
            book.submit(1, SELL, 100, 5);
            List<Trade> trades = book.submit(2, BUY, 105, 5);

            assertEquals(List.of(new Trade(1, 2, 100, 5)), trades);
        }

        @Test
        void compraAgressivaVarreVariosNiveis() {
            book.submit(1, SELL, 100, 3);
            book.submit(2, SELL, 101, 3);
            book.submit(3, SELL, 102, 3);

            List<Trade> trades = book.submit(4, BUY, 101, 7);

            assertEquals(List.of(
                    new Trade(1, 4, 100, 3),
                    new Trade(2, 4, 101, 3)), trades);
            assertEquals(101, book.bestBid());
            assertEquals(1, book.volumeAt(BUY, 101));
            assertEquals(102, book.bestAsk());
        }

        @Test
        void vendaAgressivaVarreVariosNiveis() {
            book.submit(1, BUY, 100, 5);
            book.submit(2, BUY, 99, 5);

            List<Trade> trades = book.submit(3, SELL, 99, 7);

            assertEquals(List.of(
                    new Trade(1, 3, 100, 5),
                    new Trade(2, 3, 99, 2)), trades);
            assertEquals(99, book.bestBid());
            assertEquals(3, book.volumeAt(BUY, 99));
            assertEquals(NO_PRICE, book.bestAsk());
        }

        @Test
        void naoExecutaAlemDoPrecoLimite() {
            book.submit(1, SELL, 101, 5);
            assertTrue(book.submit(2, BUY, 100, 5).isEmpty());
            assertEquals(100, book.bestBid());
            assertEquals(101, book.bestAsk());
        }
    }

    @Nested
    @DisplayName("Prioridade preço-tempo")
    class Priority {

        @Test
        void precoVemAntesDoTempo() {
            book.submit(1, SELL, 101, 5); // chegou primeiro, preço pior
            book.submit(2, SELL, 100, 5); // chegou depois, preço melhor

            List<Trade> trades = book.submit(3, BUY, 101, 5);

            assertEquals(List.of(new Trade(2, 3, 100, 5)), trades);
        }

        @Test
        void mesmoPreco_quemChegouPrimeiroExecutaPrimeiro() {
            book.submit(1, SELL, 100, 3);
            book.submit(2, SELL, 100, 3);

            List<Trade> trades = book.submit(3, BUY, 100, 4);

            assertEquals(List.of(
                    new Trade(1, 3, 100, 3),
                    new Trade(2, 3, 100, 1)), trades);
            assertEquals(2, book.volumeAt(SELL, 100));
            assertEquals(1, book.orderCountAt(SELL, 100));
        }

        @Test
        void ordemParcialmenteExecutadaMantemSuaPosicaoNaFila() {
            book.submit(1, SELL, 100, 10);
            book.submit(2, SELL, 100, 10);

            book.submit(3, BUY, 100, 4);              // come 4 da ordem 1
            List<Trade> trades = book.submit(4, BUY, 100, 7);

            assertEquals(List.of(
                    new Trade(1, 4, 100, 6),
                    new Trade(2, 4, 100, 1)), trades);
        }
    }

    @Nested
    @DisplayName("Cancelamento")
    class Cancel {

        @Test
        void cancelarRemoveDoLivro() {
            book.submit(1, BUY, 100, 10);

            assertTrue(book.cancel(1));
            assertEquals(0, book.volumeAt(BUY, 100));
            assertEquals(NO_PRICE, book.bestBid());
        }

        @Test
        void cancelarMelhorNivelAtualizaMelhorPreco() {
            book.submit(1, BUY, 100, 10);
            book.submit(2, BUY, 99, 10);

            book.cancel(1);

            assertEquals(99, book.bestBid());
        }

        @Test
        void cancelarIdDesconhecidoRetornaFalse() {
            assertFalse(book.cancel(42));
        }

        @Test
        void cancelarDuasVezesRetornaFalseNaSegunda() {
            book.submit(1, BUY, 100, 10);
            assertTrue(book.cancel(1));
            assertFalse(book.cancel(1));
        }

        @Test
        void naoDaParaCancelarOrdemTotalmenteExecutada() {
            book.submit(1, SELL, 100, 5);
            book.submit(2, BUY, 100, 5);

            assertFalse(book.cancel(1));
            assertFalse(book.cancel(2));
        }

        @Test
        void cancelarSobraDeOrdemParcialmenteExecutada() {
            book.submit(1, SELL, 100, 10);
            book.submit(2, BUY, 100, 4);

            assertTrue(book.cancel(1));
            assertEquals(NO_PRICE, book.bestAsk());
        }

        @Test
        void ordemCanceladaNaoExecuta() {
            book.submit(1, SELL, 100, 5);
            book.cancel(1);

            assertTrue(book.submit(2, BUY, 100, 5).isEmpty());
            assertEquals(100, book.bestBid());
        }

        @Test
        void cancelarNoMeioDaFilaPreservaOrdemDasOutras() {
            book.submit(1, SELL, 100, 1);
            book.submit(2, SELL, 100, 1);
            book.submit(3, SELL, 100, 1);

            book.cancel(2);
            List<Trade> trades = book.submit(4, BUY, 100, 2);

            assertEquals(List.of(
                    new Trade(1, 4, 100, 1),
                    new Trade(3, 4, 100, 1)), trades);
        }
    }

    @Nested
    @DisplayName("Validação")
    class Validation {

        @Test
        void rejeitaQuantidadeNaoPositiva() {
            assertThrows(IllegalArgumentException.class, () -> book.submit(1, BUY, 100, 0));
            assertThrows(IllegalArgumentException.class, () -> book.submit(2, BUY, 100, -5));
        }

        @Test
        void rejeitaPrecoNaoPositivo() {
            assertThrows(IllegalArgumentException.class, () -> book.submit(1, BUY, 0, 10));
        }

        @Test
        void rejeitaLadoNulo() {
            assertThrows(IllegalArgumentException.class, () -> book.submit(1, null, 100, 10));
        }

        @Test
        void rejeitaIdDuplicadoDeOrdemAtiva() {
            book.submit(1, BUY, 100, 10);
            assertThrows(IllegalArgumentException.class, () -> book.submit(1, SELL, 200, 10));
        }

        @Test
        void ordemRejeitadaNaoAlteraOLivro() {
            book.submit(1, SELL, 100, 10);
            assertThrows(IllegalArgumentException.class, () -> book.submit(1, BUY, 100, 10));
            assertEquals(10, book.volumeAt(SELL, 100));
            assertEquals(NO_PRICE, book.bestBid());
        }
    }
}
