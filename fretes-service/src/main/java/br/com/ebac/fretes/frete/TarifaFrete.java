package br.com.ebac.fretes.frete;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "tarifas", schema = "fretes")
public class TarifaFrete {

    // Uma única tarifa por região.
    @Id
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Regiao regiao;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    protected TarifaFrete() {
    }

    public TarifaFrete(Regiao regiao, BigDecimal valor) {
        this.regiao = regiao;
        this.valor = valor;
    }

    public Regiao getRegiao() {
        return regiao;
    }

    public BigDecimal getValor() {
        return valor;
    }
}