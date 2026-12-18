package br.com.ebac.orcamentos.integracao;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.springboot3.circuitbreaker.autoconfigure.CircuitBreakerAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.ConnectException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class FreteClientTest {

    private static final String URL =
            "http://fretes-teste/fretes/SUDESTE";

    private static final String RESPOSTA_OK = """
            {
              "regiao": "SUDESTE",
              "valor": 25.00
            }
            """;

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner()
                    // Carrega as propriedades reais do projeto.
                    .withInitializer(
                            new ConfigDataApplicationContextInitializer()
                    )
                    .withConfiguration(AutoConfigurations.of(
                            AopAutoConfiguration.class,
                            CircuitBreakerAutoConfiguration.class
                    ))
                    .withUserConfiguration(Config.class)
                    // Evita depender do relógio durante os testes.
                    .withPropertyValues(
                            "resilience4j.circuitbreaker.instances.fretes"
                                    + ".wait-duration-in-open-state=1h"
                    );

    @Test
    void deveRetornarTarifaQuandoServicoResponder() {
        runner.run(context -> {
            FreteClient client = context.getBean(FreteClient.class);
            MockRestServiceServer server =
                    context.getBean(MockRestServiceServer.class);

            server.expect(requestTo(URL))
                    .andRespond(withSuccess(
                            RESPOSTA_OK,
                            MediaType.APPLICATION_JSON
                    ));

            BigDecimal valor = client.calcular("SUDESTE");

            assertNotNull(valor);
            assertEquals(
                    0,
                    new BigDecimal("25.00").compareTo(valor)
            );

            server.verify();
        });
    }

    @Test
    void deveUsarFallbackQuandoConexaoFalhar() {
        runner.run(context -> {
            FreteClient client = context.getBean(FreteClient.class);
            MockRestServiceServer server =
                    context.getBean(MockRestServiceServer.class);

            server.expect(requestTo(URL))
                    .andRespond(withException(
                            new ConnectException("Conexão recusada")
                    ));

            assertNull(client.calcular("SUDESTE"));
            assertEquals(
                    1,
                    circuito(context.getBean(
                            CircuitBreakerRegistry.class
                    )).getMetrics().getNumberOfFailedCalls()
            );

            server.verify();
        });
    }

    @Test
    void deveUsarFallbackQuandoServicoRetornarErro500() {
        runner.run(context -> {
            FreteClient client = context.getBean(FreteClient.class);
            MockRestServiceServer server =
                    context.getBean(MockRestServiceServer.class);

            server.expect(requestTo(URL))
                    .andRespond(withServerError());

            assertNull(client.calcular("SUDESTE"));

            server.verify();
        });
    }

    @Test
    void deveRejeitarTarifaInexistenteSemContarComoFalha() {
        runner.run(context -> {
            FreteClient client = context.getBean(FreteClient.class);
            MockRestServiceServer server =
                    context.getBean(MockRestServiceServer.class);

            CircuitBreaker breaker = circuito(
                    context.getBean(CircuitBreakerRegistry.class)
            );

            server.expect(requestTo(URL))
                    .andRespond(withStatus(HttpStatus.NOT_FOUND));

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> client.calcular("SUDESTE")
            );

            assertAll(
                    () -> assertEquals(
                            HttpStatus.UNPROCESSABLE_ENTITY,
                            exception.getStatusCode()
                    ),
                    () -> assertEquals(
                            0,
                            breaker.getMetrics().getNumberOfFailedCalls()
                    ),
                    () -> assertEquals(
                            0,
                            breaker.getMetrics().getNumberOfBufferedCalls()
                    ),
                    () -> assertEquals(
                            CircuitBreaker.State.CLOSED,
                            breaker.getState()
                    )
            );

            server.verify();
        });
    }

    @Test
    void deveAbrirCircuitoEBloquearQuintaChamadaHttp() {
        runner.run(context -> {
            FreteClient client = context.getBean(FreteClient.class);
            MockRestServiceServer server =
                    context.getBean(MockRestServiceServer.class);

            CircuitBreaker breaker = circuito(
                    context.getBean(CircuitBreakerRegistry.class)
            );

            // Somente quatro chamadas HTTP são permitidas neste teste.
            server.expect(times(4), requestTo(URL))
                    .andRespond(withServerError());

            for (int i = 0; i < 4; i++) {
                assertNull(client.calcular("SUDESTE"));
            }

            assertEquals(
                    CircuitBreaker.State.OPEN,
                    breaker.getState()
            );

            // Deve usar o fallback sem executar uma quinta chamada HTTP.
            assertNull(client.calcular("SUDESTE"));

            assertEquals(
                    1,
                    breaker.getMetrics().getNumberOfNotPermittedCalls()
            );

            server.verify();
        });
    }

    @Test
    void deveFecharCircuitoAposDuasChamadasDeRecuperacao() {
        runner.run(context -> {
            FreteClient client = context.getBean(FreteClient.class);
            MockRestServiceServer server =
                    context.getBean(MockRestServiceServer.class);

            CircuitBreaker breaker = circuito(
                    context.getBean(CircuitBreakerRegistry.class)
            );

            server.expect(times(4), requestTo(URL))
                    .andRespond(withServerError());

            server.expect(times(2), requestTo(URL))
                    .andRespond(withSuccess(
                            RESPOSTA_OK,
                            MediaType.APPLICATION_JSON
                    ));

            for (int i = 0; i < 4; i++) {
                assertNull(client.calcular("SUDESTE"));
            }

            assertEquals(
                    CircuitBreaker.State.OPEN,
                    breaker.getState()
            );

            // Avança o estado sem fazer o teste aguardar dez segundos.
            breaker.transitionToHalfOpenState();

            assertNotNull(client.calcular("SUDESTE"));
            assertEquals(
                    CircuitBreaker.State.HALF_OPEN,
                    breaker.getState()
            );

            assertNotNull(client.calcular("SUDESTE"));
            assertEquals(
                    CircuitBreaker.State.CLOSED,
                    breaker.getState()
            );

            server.verify();
        });
    }

    private static CircuitBreaker circuito(
            CircuitBreakerRegistry registry) {

        return registry.circuitBreaker("fretes");
    }

    @Configuration(proxyBeanMethods = false)
    static class Config {

        private final RestClient.Builder builder =
                RestClient.builder()
                        .baseUrl("http://fretes-teste");

        private final MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        @Bean
        MockRestServiceServer servidorSimulado() {
            return server;
        }

        @Bean
        FreteClient freteClient() {
            // O Spring aplica o aspecto ao bean criado.
            return new FreteClient(builder.build());
        }
    }
}