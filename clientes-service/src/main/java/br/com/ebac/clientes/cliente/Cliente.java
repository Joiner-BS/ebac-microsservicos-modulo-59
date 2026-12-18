package br.com.ebac.clientes.cliente;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "clientes", schema = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String nome;

    // Armazena o nome da região, sem depender da posição no enum.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Regiao regiao;

    // Construtor exigido pelo JPA.
    protected Cliente() {
    }

    public Cliente(String nome, Regiao regiao) {
        this.nome = nome;
        this.regiao = regiao;
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Regiao getRegiao() {
        return regiao;
    }
}