package br.com.ebac.orcamentos.orcamento;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrcamentoRepository
        extends JpaRepository<Orcamento, UUID> {
}