package br.com.ebac.clientes.cliente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Dados aceitos pela API no cadastro.
public record ClienteRequest(
        @NotBlank
        @Size(max = 100)
        String nome,

        @NotNull
        Regiao regiao
) {
}