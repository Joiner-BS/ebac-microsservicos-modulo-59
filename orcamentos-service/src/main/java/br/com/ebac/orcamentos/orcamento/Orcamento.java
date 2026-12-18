package br.com.ebac.orcamentos.orcamento;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orcamentos", schema = "orcamentos")
public class Orcamento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Identificador externo, sem relacionamento JPA com Clientes.
    @Column(name = "cliente_id", nullable = false)
    private UUID clienteId;

    @Column(name = "cliente_nome", nullable = false, length = 100)
    private String clienteNome;

    @Column(nullable = false, length = 20)
    private String regiao;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusOrcamento status;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal;

    // Permanecem nulos quando o frete não puder ser calculado.
    @Column(precision = 19, scale = 2)
    private BigDecimal frete;

    @Column(precision = 19, scale = 2)
    private BigDecimal total;

    @ElementCollection
    @CollectionTable(
            name = "itens_orcamento",
            schema = "orcamentos",
            joinColumns = @JoinColumn(name = "orcamento_id")
    )
    @OrderColumn(name = "posicao")
    private List<ItemOrcamento> itens = new ArrayList<>();

    protected Orcamento() {
    }

    public Orcamento(
            UUID clienteId,
            String clienteNome,
            String regiao,
            List<ItemOrcamento> itens,
            BigDecimal frete) {

        this.clienteId = clienteId;
        this.clienteNome = clienteNome;
        this.regiao = regiao;
        this.criadoEm = Instant.now();
        this.itens = new ArrayList<>(itens);

        this.subtotal = itens.stream()
                .map(ItemOrcamento::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        this.frete = frete;

        // Frete indisponível não significa frete grátis.
        this.status = frete == null
                ? StatusOrcamento.FRETE_PENDENTE
                : StatusOrcamento.COMPLETO;

        this.total = frete == null
                ? null
                : subtotal.add(frete);
    }

    public UUID getId() {
        return id;
    }

    public UUID getClienteId() {
        return clienteId;
    }

    public String getClienteNome() {
        return clienteNome;
    }

    public String getRegiao() {
        return regiao;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public StatusOrcamento getStatus() {
        return status;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getFrete() {
        return frete;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public List<ItemOrcamento> getItens() {
        return List.copyOf(itens);
    }
}