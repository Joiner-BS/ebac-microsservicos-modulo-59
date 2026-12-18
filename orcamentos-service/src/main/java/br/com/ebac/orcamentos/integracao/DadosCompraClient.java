package br.com.ebac.orcamentos.integracao;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class DadosCompraClient {

    private final RestClient clientes;
    private final RestClient produtos;

    public DadosCompraClient(
            @Qualifier("clientesRestClient") RestClient clientes,
            @Qualifier("produtosRestClient") RestClient produtos) {

        this.clientes = clientes;
        this.produtos = produtos;
    }

    public ClienteDados buscarCliente(UUID id) {
        return buscar(
                clientes,
                "/clientes/{id}",
                id,
                ClienteDados.class,
                "Cliente"
        );
    }

    public ProdutoDados buscarProduto(UUID id) {
        return buscar(
                produtos,
                "/produtos/{id}",
                id,
                ProdutoDados.class,
                "Produto"
        );
    }

    private <T> T buscar(
            RestClient client,
            String caminho,
            UUID id,
            Class<T> tipo,
            String recurso) {

        try {
            T dados = client.get()
                    .uri(caminho, id)
                    .retrieve()
                    .body(tipo);

            if (dados == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        recurso + ": serviço retornou resposta vazia."
                );
            }

            return dados;

        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                // O orçamento não pode usar um cadastro inexistente.
                throw new ResponseStatusException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        recurso + " não encontrado.",
                        exception
                );
            }

            if (exception.getStatusCode().is5xxServerError()) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        recurso + ": serviço temporariamente indisponível.",
                        exception
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    recurso + ": resposta HTTP inesperada.",
                    exception
            );

        } catch (ResourceAccessException exception) {
            // Inclui conexão recusada e limites de espera excedidos.
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    recurso + ": não foi possível acessar o serviço.",
                    exception
            );

        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    recurso + ": não foi possível interpretar a resposta.",
                    exception
            );
        }
    }

    // Contratos locais para receber os dados por HTTP.
    public record ClienteDados(
            UUID id,
            String nome,
            String regiao
    ) {
    }

    public record ProdutoDados(
            UUID id,
            String nome,
            BigDecimal preco
    ) {
    }
}
