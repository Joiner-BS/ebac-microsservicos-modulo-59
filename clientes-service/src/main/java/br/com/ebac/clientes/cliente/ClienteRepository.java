package br.com.ebac.clientes.cliente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

// Acessa somente a entidade pertencente ao serviço Clientes.
public interface ClienteRepository extends JpaRepository<Cliente, UUID> {
}
