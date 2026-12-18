package br.com.ebac.clientes.cliente;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class ClienteService {

    private final ClienteRepository repository;

    public ClienteService(ClienteRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ClienteResponse cadastrar(ClienteRequest request) {
        Cliente cliente = new Cliente(
                request.nome().strip(),
                request.regiao()
        );

        return ClienteResponse.de(repository.save(cliente));
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(UUID id) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente não encontrado."
                ));

        return ClienteResponse.de(cliente);
    }

    @Transactional(readOnly = true)
    public java.util.List<ClienteResponse> listar() {
        return repository.findAll(
                        org.springframework.data.domain.Sort.by("nome", "id"))
                .stream()
                .map(ClienteResponse::de)
                .toList();
    }

}