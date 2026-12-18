package br.com.ebac.orcamentos.orcamento;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class RegistroOrcamentoService {

    private final OrcamentoRepository repository;

    public RegistroOrcamentoService(OrcamentoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public OrcamentoResponse salvar(Orcamento orcamento) {
        return OrcamentoResponse.de(repository.save(orcamento));
    }

    @Transactional(readOnly = true)
    public OrcamentoResponse buscar(UUID id) {
        Orcamento orcamento = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Orçamento não encontrado."
                ));

        return OrcamentoResponse.de(orcamento);
    }
}
