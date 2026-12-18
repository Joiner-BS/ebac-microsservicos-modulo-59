package br.com.ebac.fretes.frete;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TarifaFreteRepository
        extends JpaRepository<TarifaFrete, Regiao> {
}