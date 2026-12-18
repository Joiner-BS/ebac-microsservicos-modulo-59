package br.com.ebac.fretes.frete;

import java.math.BigDecimal;

public record FreteResponse(
        Regiao regiao,
        BigDecimal valor
) {

    public static FreteResponse de(TarifaFrete tarifa) {
        return new FreteResponse(
                tarifa.getRegiao(),
                tarifa.getValor()
        );
    }
}