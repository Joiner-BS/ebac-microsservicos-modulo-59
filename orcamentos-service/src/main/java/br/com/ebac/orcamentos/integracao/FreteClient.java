package br.com.ebac.orcamentos.integracao;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Component
public class FreteClient {

    private static final Logger log =
            LoggerFactory.getLogger(FreteClient.class);

    private final RestClient client;

    public FreteClient(
            @Qualifier("fretesRestClient") RestClient client) {

        this.client = client;
    }

    @CircuitBreaker(
            name = "fretes",
            fallbackMethod = "freteIndisponivel"
    )
    public BigDecimal calcular(String regiao) {
        FreteDados dados = client.get()
                .uri("/fretes/{regiao}", regiao)
                .retrieve()
                .onStatus(
                        status -> status.is4xxClientError(),
                        (request, response) -> {
                            if (response.getStatusCode().value() == 404) {
                                throw new ResponseStatusException(
                                        HttpStatus.UNPROCESSABLE_ENTITY,
                                        "Tarifa não cadastrada para a região."
                                );
                            }

                            throw new ResponseStatusException(
                                    HttpStatus.BAD_GATEWAY,
                                    "Serviço de Fretes rejeitou a consulta."
                            );
                        }
                )
                .body(FreteDados.class);

        // Uma resposta inválida não pode produzir orçamento completo.
        if (dados == null
                || dados.valor() == null
                || dados.valor().signum() < 0
                || !regiao.equals(dados.regiao())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Serviço de Fretes retornou dados inválidos."
            );
        }

        return dados.valor();
    }

    // Fallback para conexão recusada ou tempo de espera excedido.
    private BigDecimal freteIndisponivel(
            String regiao,
            ResourceAccessException exception) {

        return registrarPendencia(regiao, exception);
    }

    // Fallback para respostas HTTP 5xx do serviço de Fretes.
    private BigDecimal freteIndisponivel(
            String regiao,
            HttpServerErrorException exception) {

        return registrarPendencia(regiao, exception);
    }

    // Fallback quando o circuito já está aberto.
    private BigDecimal freteIndisponivel(
            String regiao,
            CallNotPermittedException exception) {

        return registrarPendencia(regiao, exception);
    }

    private BigDecimal registrarPendencia(
            String regiao,
            Exception exception) {

        log.warn(
                "Frete pendente para a região {}. Motivo: {}",
                regiao,
                exception.getClass().getSimpleName()
        );

        // Ausência de valor: não representa frete grátis.
        return null;
    }

    public record FreteDados(
            String regiao,
            BigDecimal valor
    ) {
    }
}