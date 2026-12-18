package br.com.ebac.orcamentos.orcamento;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrcamentoResponse(
        UUID id,
        UUID clienteId,
        String clienteNome,
        String regiao,
        Instant criadoEm,
        StatusOrcamento status,
        String mensagem,
        BigDecimal subtotal,
        BigDecimal frete,
        BigDecimal total,
        List<ItemResponse> itens
) {

    public static OrcamentoResponse de(Orcamento orcamento) {
        String mensagem =
                orcamento.getStatus() == StatusOrcamento.COMPLETO
                        ? "Orçamento completo."
                        : "Frete indisponível. Orçamento incompleto, "
                          + "aguardando cálculo do frete.";

        List<ItemResponse> itens = orcamento.getItens().stream()
                .map(item -> new ItemResponse(
                        item.getProdutoId(),
                        item.getProdutoNome(),
                        item.getPrecoUnitario(),
                        item.getQuantidade(),
                        item.getSubtotal()
                ))
                .toList();

        return new OrcamentoResponse(
                orcamento.getId(),
                orcamento.getClienteId(),
                orcamento.getClienteNome(),
                orcamento.getRegiao(),
                orcamento.getCriadoEm(),
                orcamento.getStatus(),
                mensagem,
                orcamento.getSubtotal(),
                orcamento.getFrete(),
                orcamento.getTotal(),
                itens
        );
    }

    public record ItemResponse(
            UUID produtoId,
            String produtoNome,
            BigDecimal precoUnitario,
            int quantidade,
            BigDecimal subtotal
    ) {
    }
}