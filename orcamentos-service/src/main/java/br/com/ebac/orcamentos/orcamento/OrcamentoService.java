package br.com.ebac.orcamentos.orcamento;

import br.com.ebac.orcamentos.integracao.DadosCompraClient;
import br.com.ebac.orcamentos.integracao.FreteClient;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrcamentoService {

    private final DadosCompraClient dadosCompra;
    private final FreteClient fretes;
    private final RegistroOrcamentoService registro;

    public OrcamentoService(
            DadosCompraClient dadosCompra,
            FreteClient fretes,
            RegistroOrcamentoService registro) {

        this.dadosCompra = dadosCompra;
        this.fretes = fretes;
        this.registro = registro;
    }

    public OrcamentoResponse criar(OrcamentoRequest request) {
        // Consulta o domínio de Clientes por HTTP.
        var cliente = dadosCompra.buscarCliente(request.clienteId());

        List<ItemOrcamento> itens = new ArrayList<>();

        for (var solicitado : request.itens()) {
            // Obtém o preço no serviço Produtos.
            var produto =
                    dadosCompra.buscarProduto(solicitado.produtoId());

            itens.add(new ItemOrcamento(
                    produto.id(),
                    produto.nome(),
                    produto.preco(),
                    solicitado.quantidade()
            ));
        }

        // Chamada ao bean separado: permite aplicar o Circuit Breaker.
        BigDecimal valorFrete = fretes.calcular(cliente.regiao());

        Orcamento orcamento = new Orcamento(
                cliente.id(),
                cliente.nome(),
                cliente.regiao(),
                itens,
                valorFrete
        );

        // A transação de gravação começa somente neste ponto.
        return registro.salvar(orcamento);
    }

    public OrcamentoResponse buscar(UUID id) {
        return registro.buscar(id);
    }
}