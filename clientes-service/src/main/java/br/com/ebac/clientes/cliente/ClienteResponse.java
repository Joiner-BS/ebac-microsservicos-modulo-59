package br.com.ebac.clientes.cliente;

import java.util.UUID;

// Contrato de resposta, separado da entidade persistente.
public record ClienteResponse(
        UUID id,
        String nome,
        Regiao regiao
) {

    public static ClienteResponse de(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getNome(),
                cliente.getRegiao()
        );
    }
}