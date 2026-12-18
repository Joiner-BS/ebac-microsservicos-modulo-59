package br.com.ebac.orcamentos.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class IntegracoesConfig {

    @Bean
    public RestClient clientesRestClient(
            RestClient.Builder builder,
            @Value("${integracoes.clientes-url}") String url) {

        return criar(builder, url);
    }

    @Bean
    public RestClient produtosRestClient(
            RestClient.Builder builder,
            @Value("${integracoes.produtos-url}") String url) {

        return criar(builder, url);
    }

    @Bean
    public RestClient fretesRestClient(
            RestClient.Builder builder,
            @Value("${integracoes.fretes-url}") String url) {

        return criar(builder, url);
    }

    private RestClient criar(RestClient.Builder builder, String url) {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));

        // Cada cliente recebe seu endereço e sua configuração.
        return builder.clone()
                .baseUrl(url)
                .requestFactory(factory)
                .build();
    }
}