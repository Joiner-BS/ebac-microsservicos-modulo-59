package br.com.ebac.orcamentos.orcamento;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrcamentoTest {

    @Test
    void deveCalcularSubtotalFreteETotal() {
        Orcamento orcamento = criarOrcamento(
                new BigDecimal("25.00")
        );

        assertAll(
                () -> assertEquals(
                        StatusOrcamento.COMPLETO,
                        orcamento.getStatus()
                ),
                () -> assertValor("380.00", orcamento.getSubtotal()),
                () -> assertValor("25.00", orcamento.getFrete()),
                () -> assertValor("405.00", orcamento.getTotal())
        );
    }

    @Test
    void devePreservarSubtotalSemInventarFreteOuTotal() {
        Orcamento orcamento = criarOrcamento(null);

        assertAll(
                () -> assertEquals(
                        StatusOrcamento.FRETE_PENDENTE,
                        orcamento.getStatus()
                ),
                () -> assertValor("380.00", orcamento.getSubtotal()),
                () -> assertNull(orcamento.getFrete()),
                () -> assertNull(orcamento.getTotal())
        );
    }

    @Test
    void deveDistinguirFreteGratisDeFretePendente() {
        Orcamento orcamento = criarOrcamento(
                new BigDecimal("0.00")
        );

        assertAll(
                () -> assertEquals(
                        StatusOrcamento.COMPLETO,
                        orcamento.getStatus()
                ),
                () -> assertValor("0.00", orcamento.getFrete()),
                () -> assertValor("380.00", orcamento.getTotal())
        );
    }

    @Test
    void deveCalcularValoresDecimaisSemPerderPrecisao() {
        ItemOrcamento item = new ItemOrcamento(
                UUID.randomUUID(),
                "Produto de teste",
                new BigDecimal("0.10"),
                3
        );

        Orcamento orcamento = new Orcamento(
                UUID.randomUUID(),
                "Cliente de teste",
                "SUDESTE",
                List.of(item),
                new BigDecimal("0.20")
        );

        assertAll(
                () -> assertValor("0.30", item.getSubtotal()),
                () -> assertValor("0.30", orcamento.getSubtotal()),
                () -> assertValor("0.50", orcamento.getTotal())
        );
    }

    private Orcamento criarOrcamento(BigDecimal frete) {
        List<ItemOrcamento> itens = List.of(
                new ItemOrcamento(
                        UUID.randomUUID(),
                        "Teclado",
                        new BigDecimal("150.00"),
                        2
                ),
                new ItemOrcamento(
                        UUID.randomUUID(),
                        "Mouse",
                        new BigDecimal("80.00"),
                        1
                )
        );

        return new Orcamento(
                UUID.randomUUID(),
                "Ana",
                "SUDESTE",
                itens,
                frete
        );
    }

    private void assertValor(String esperado, BigDecimal atual) {
        assertNotNull(atual);

        // Compara o valor numérico, independentemente da escala.
        assertEquals(
                0,
                new BigDecimal(esperado).compareTo(atual),
                () -> "Esperado " + esperado + ", obtido " + atual
        );
    }
}