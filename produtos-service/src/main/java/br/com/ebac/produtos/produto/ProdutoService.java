package br.com.ebac.produtos.produto;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class ProdutoService {

    private final ProdutoRepository repository;

    public ProdutoService(ProdutoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ProdutoResponse cadastrar(ProdutoRequest request) {
        Produto produto = new Produto(
                request.nome().strip(),
                request.preco()
        );

        return ProdutoResponse.de(repository.save(produto));
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscar(UUID id) {
        Produto produto = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produto não encontrado."
                ));

        return ProdutoResponse.de(produto);
    }

    @Transactional(readOnly = true)
    public java.util.List<ProdutoResponse> listar() {
        return repository.findAll(
                        org.springframework.data.domain.Sort.by("nome", "id"))
                .stream()
                .map(ProdutoResponse::de)
                .toList();
    }

}