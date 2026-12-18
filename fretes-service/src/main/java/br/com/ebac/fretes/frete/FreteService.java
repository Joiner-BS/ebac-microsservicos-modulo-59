package br.com.ebac.fretes.frete;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FreteService {

    private final TarifaFreteRepository repository;

    public FreteService(TarifaFreteRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public FreteResponse definirTarifa(
            Regiao regiao,
            TarifaFreteRequest request) {

        // Cria ou substitui a tarifa da região informada.
        TarifaFrete tarifa = new TarifaFrete(
                regiao,
                request.valor()
        );

        return FreteResponse.de(repository.save(tarifa));
    }

    @Transactional(readOnly = true)
    public FreteResponse calcular(Regiao regiao) {
        TarifaFrete tarifa = repository.findById(regiao)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tarifa não cadastrada para a região."
                ));

        return FreteResponse.de(tarifa);
    }
}