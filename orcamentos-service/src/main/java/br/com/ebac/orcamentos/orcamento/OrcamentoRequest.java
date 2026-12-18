package br.com.ebac.orcamentos.orcamento;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record OrcamentoRequest(
        @NotNull
        UUID clienteId,

        @NotNull
        @Size(min = 1, max = 50)
        List<@NotNull @Valid ItemRequest> itens
) {

    public record ItemRequest(
            @NotNull
            UUID produtoId,

            @NotNull
            @Min(1)
            @Max(1000)
            Integer quantidade
    ) {
    }
}